package com.example.data

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class BackendHealthResponse(
  val status: String = "ok",
  val service: String = "vgo-backend",
  val timestamp: String = "",
)

@JsonClass(generateAdapter = true)
data class RemoteChannelDto(
  val id: String = "",
  val name: String = "",
  val channelNumber: Int = 1,
  val categoryName: String = "General",
  val m3uUrl: String = "",
  val m3u8Url: String = "",
  val backupUrls: List<String> = emptyList(),
  val epgId: String = "",
  val quality: String = "HD",
  val country: String = "Nepal",
  val language: String = "Nepali",
  val enabled: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class RemoteSyncChannelRequest(
  val name: String,
  val channelNumber: Int,
  val categoryName: String,
  val m3uUrl: String,
  val m3u8Url: String,
  val backupUrls: List<String>,
  val quality: String,
  val enabled: Boolean,
)

interface VgoBackendService {
  @GET("api/v1/health")
  suspend fun health(): BackendHealthResponse

  @GET("api/v1/channels")
  suspend fun getChannels(@Header("Authorization") bearer: String? = null): List<RemoteChannelDto>

  @POST("api/v1/channels")
  suspend fun pushChannel(
    @Header("Authorization") bearer: String?,
    @Body payload: RemoteSyncChannelRequest,
  ): RemoteChannelDto
}

object NestBackendClientFactory {
  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  val httpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
    .build()

  fun create(baseUrl: String): VgoBackendService {
    val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
    return Retrofit.Builder()
      .baseUrl(normalized)
      .client(httpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(VgoBackendService::class.java)
  }
}
