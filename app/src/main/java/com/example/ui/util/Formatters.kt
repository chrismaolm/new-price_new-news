package com.example.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
  fun formatPrice(price: Double?, currency: String = "USD"): String {
    if (price == null) return "--"
    val symbol = when (currency.uppercase(Locale.US)) {
      "USD" -> "$"
      "EUR" -> "€"
      "JPY" -> "¥"
      "GBP" -> "£"
      "KRW" -> "₩"
      "TWD" -> "NT$"
      "HKD" -> "HK$"
      else -> "$currency "
    }
    return if (price >= 1000) {
      String.format(Locale.US, "%s%,.1f", symbol, price)
    } else {
      String.format(Locale.US, "%s%.2f", symbol, price)
    }
  }

  fun formatPct(fraction: Double?, showPlus: Boolean = true): String {
    if (fraction == null) return "--"
    val pct = fraction * 100.0
    val sign = if (showPlus && pct > 0) "+" else ""
    return String.format(Locale.US, "%s%.2f%%", sign, pct)
  }

  fun formatMarketCap(cap: Double?): String {
    if (cap == null || cap <= 0) return "--"
    return when {
      cap >= 1e12 -> String.format(Locale.US, "$%.2fT", cap / 1e12)
      cap >= 1e9 -> String.format(Locale.US, "$%.1fB", cap / 1e9)
      cap >= 1e6 -> String.format(Locale.US, "$%.0fM", cap / 1e6)
      else -> String.format(Locale.US, "$%.0f", cap)
    }
  }

  fun formatVolume(vol: Double?): String {
    if (vol == null || vol <= 0) return "--"
    return when {
      vol >= 1e9 -> String.format(Locale.US, "%.2fB", vol / 1e9)
      vol >= 1e6 -> String.format(Locale.US, "%.1fM", vol / 1e6)
      vol >= 1e3 -> String.format(Locale.US, "%.0fK", vol / 1e3)
      else -> String.format(Locale.US, "%.0f", vol)
    }
  }

  fun formatRelativeTime(epochMs: Long): String {
    if (epochMs <= 0L) return "尚未同步"
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
      mins < 1 -> "刚刚"
      mins < 60 -> "${mins} 分钟前"
      hours < 24 -> "${hours} 小时前"
      days < 7 -> "${days} 天前"
      else -> {
        val sdf = SimpleDateFormat("MM/dd HH:mm", Locale.CHINA)
        sdf.format(Date(epochMs))
      }
    }
  }

  fun formatClockTime(epochMs: Long): String {
    if (epochMs <= 0L) return "未同步"
    val sdf = SimpleDateFormat("MM/dd HH:mm", Locale.CHINA)
    return sdf.format(Date(epochMs))
  }

  fun parseSpark(csv: String): List<Double> {
    if (csv.isBlank()) return emptyList()
    return csv.split(",").mapNotNull { it.toDoubleOrNull() }
  }

  fun parseCsv(csv: String): List<String> {
    if (csv.isBlank()) return emptyList()
    return csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
  }

  fun topicToZh(topic: String): String = when (topic.lowercase(Locale.US)) {
    "capacity" -> "产能扩张"
    "compute" -> "算力芯片"
    "financing" -> "融资资本"
    "mna" -> "并购重组"
    "regulation" -> "监管政策"
    "shortage" -> "供应短缺"
    "marche" -> "市场动态"
    "entreprises" -> "公司动态"
    "infra" -> "基础设施"
    "modeles" -> "模型进展"
    "wire" -> "快讯电报"
    else -> topic
  }

  fun trendToZh(trend: String): String = when (trend.lowercase(Locale.US)) {
    "up" -> "上升趋势"
    "down" -> "下降趋势"
    "sideways", "flat" -> "震荡整理"
    else -> "观察"
  }

  fun regimeToZh(state: String): String = when (state.lowercase(Locale.US)) {
    "risk_on" -> "风险偏好回升"
    "risk_off" -> "避险防御"
    "neutral", "mixed" -> "中性震荡"
    else -> "市场观察"
  }
}
