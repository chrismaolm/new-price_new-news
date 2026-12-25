package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.Protocol
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface SiliconFloorApi {
  @GET("api/v1/desk")
  suspend fun getDesk(
    @Query("lang") lang: String = "en",
  ): DeskResponseDto

  @GET("api/v1/news")
  suspend fun getNews(
    @Query("limit") limit: Int = 60,
  ): NewsResponseDto
}

object SiliconFloorNetwork {
  private const val BASE_URL = "https://siliconfloor.com/"

  private val moshi: Moshi by lazy {
    Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  private val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
      .retryOnConnectionFailure(true)
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .addInterceptor { chain ->
        val req = chain.request().newBuilder()
          .header("Accept", "application/json")
          .header("User-Agent", "SiliconPulse-Android/1.0")
          .build()
        chain.proceed(req)
      }
      .build()
  }

  val api: SiliconFloorApi by lazy {
    Retrofit.Builder()
      .baseUrl(BASE_URL)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(SiliconFloorApi::class.java)
  }
}
