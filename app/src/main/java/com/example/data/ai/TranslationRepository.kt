package com.example.data.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiTranslation"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class TranslationInput(
  val id: String,
  val title: String,
  val summary: String,
  val symbols: List<String> = emptyList(),
)

data class TranslatedArticle(
  val id: String,
  val titleZh: String,
  val summaryZh: String,
  val isPlaceholder: Boolean = false,
)

interface TranslationRepository {
  val isAiConfigured: Boolean
  val statusNotice: String

  suspend fun translateBatch(items: List<TranslationInput>): List<TranslatedArticle>
}

class GeminiTranslationRepository : TranslationRepository {
  override val isAiConfigured: Boolean = true
  override val statusNotice: String = "Gemini 实时中文精译已启用"

  private val translationItemSchema = Schema.obj(
    properties = mapOf(
      "id" to Schema.string(description = "Original article id copied verbatim"),
      "titleZh" to Schema.string(description = "Concise, accurate Simplified Chinese headline"),
      "summaryZh" to Schema.string(description = "Accurate Simplified Chinese summary; empty string if input summary is empty"),
    ),
  )

  private val batchResponseSchema = Schema.obj(
    properties = mapOf(
      "translations" to Schema.array(
        items = translationItemSchema,
        description = "Translated articles preserving each input id",
      ),
    ),
  )

  private val systemPrompt = content {
    text(
      "你是专业的半导体与人工智能财经新闻翻译编辑。将输入的外文新闻（可能是英文或法文）精准、自然地翻译成简体中文。" +
        "保留准确的股票代码、公司通用简称（如英伟达、台积电、阿斯麦、美光、博通、迈威尔、AMD、Meta、OpenAI、Anthropic）和关键财务数字。" +
        "标题简洁专业，摘要忠实原文不扩写。不要输出多余解释，严格按 JSON schema 返回并原样保留每条新闻的 id。",
    )
  }

  private fun createConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = batchResponseSchema
    maxOutputTokens = 8192
    thinkingConfig = thinkingConfig {
      thinkingLevel = level
    }
  }

  private val primaryModel: GenerativeModel by lazy {
    // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = createConfig(ThinkingLevel.LOW),
      systemInstruction = systemPrompt,
    )
  }

  private val fallbackModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = createConfig(ThinkingLevel.MINIMAL),
      systemInstruction = systemPrompt,
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to gemini-3.5-flash-lite", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back to gemini-3.5-flash-lite", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  override suspend fun translateBatch(items: List<TranslationInput>): List<TranslatedArticle> {
    if (items.isEmpty()) return emptyList()

    val inputJsonArray = JSONArray()
    items.forEach { item ->
      inputJsonArray.put(
        JSONObject().apply {
          put("id", item.id)
          put("title", item.title)
          put("summary", item.summary)
          if (item.symbols.isNotEmpty()) {
            put("symbols", JSONArray(item.symbols))
          }
        },
      )
    }

    val prompt = "请将以下 ${items.size} 条科技与半导体新闻翻译为简体中文：\n$inputJsonArray"

    val rawJson = runWithFallback { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
        }
      }
      buffer.toString()
    }

    if (rawJson.isBlank()) {
      throw IllegalStateException("翻译服务返回了空响应")
    }

    val root = JSONObject(rawJson)
    val arr = root.getJSONArray("translations")
    val results = mutableListOf<TranslatedArticle>()
    for (i in 0 until arr.length()) {
      val obj = arr.getJSONObject(i)
      val id = obj.optString("id").trim()
      val titleZh = obj.optString("titleZh").trim()
      val summaryZh = obj.optString("summaryZh").trim()
      if (id.isNotEmpty() && titleZh.isNotEmpty()) {
        results.add(
          TranslatedArticle(
            id = id,
            titleZh = titleZh,
            summaryZh = summaryZh,
            isPlaceholder = false,
          ),
        )
      }
    }
    return results
  }
}
