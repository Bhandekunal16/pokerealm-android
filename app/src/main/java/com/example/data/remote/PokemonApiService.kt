package com.example.data.remote

import com.example.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface PokemonApiService {
  @GET("pokemon")
  suspend fun getPokemonList(
    @Query("type") type: String = "pokemon",
    @Query("limit") limit: Int = 20,
    @Query("offset") offset: Int = 0,
  ): Response<ResponseBody>

  @GET("pokemon")
  suspend fun getPokemonDetail(
    @Query("type") type: String = "pokemon",
    @Query("value") value: String,
  ): Response<ResponseBody>

  @GET("pokemon")
  suspend fun getMoveDetail(
    @Query("type") type: String = "move",
    @Query("value") value: String,
  ): Response<ResponseBody>

  @GET("pokemon")
  suspend fun getAbilityDetail(
    @Query("type") type: String = "ability",
    @Query("value") value: String,
  ): Response<ResponseBody>

  @GET("pokemon")
  suspend fun getTypeDetail(
    @Query("type") type: String = "type",
    @Query("value") value: String,
  ): Response<ResponseBody>

  companion object {
    private const val DEFAULT_BASE_URL = "https://free-api-server.vercel.app/"

    fun normalizeBaseUrl(rawUrl: String): String {
      val trimmed = rawUrl.trim().ifBlank { DEFAULT_BASE_URL }
      if (!trimmed.startsWith("https://", ignoreCase = true)) {
        return DEFAULT_BASE_URL
      }
      val parsedHost =
        runCatching { java.net.URI(trimmed).host }.getOrNull()?.trim().orEmpty()
      if (parsedHost.isBlank()) {
        return DEFAULT_BASE_URL
      }
      val withoutTrailingSlash = trimmed.trimEnd('/')
      val rootUrl =
        if (withoutTrailingSlash.endsWith("/pokemon", ignoreCase = true)) {
          withoutTrailingSlash.dropLast("/pokemon".length)
        } else {
          withoutTrailingSlash
        }
      return "$rootUrl/"
    }

    fun create(): PokemonApiService {
      val baseUrl = normalizeBaseUrl(BuildConfig.POKEMON_API_BASE_URL)

      val logger =
        HttpLoggingInterceptor().apply {
          level =
            if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        }

      val client =
        OkHttpClient.Builder()
          .connectTimeout(12, TimeUnit.SECONDS)
          .readTimeout(15, TimeUnit.SECONDS)
          .writeTimeout(12, TimeUnit.SECONDS)
          .callTimeout(30, TimeUnit.SECONDS)
          .followSslRedirects(true)
          .retryOnConnectionFailure(true)
          .addInterceptor(logger)
          .build()

      return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .build()
        .create(PokemonApiService::class.java)
    }
  }
}
