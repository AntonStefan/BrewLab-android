package com.example.brewlab.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Builds the single Retrofit instance the app uses (manual wiring, no Hilt in M2). */
object RetrofitClient {

    /**
     * 10.0.2.2 is the Android emulator's alias for the host PC, where `node server/server.js` runs.
     * On a physical phone, replace it with the PC's LAN IP and allow it in network_security_config.xml.
     */
    const val BASE_URL = "http://10.0.2.2:8080/"

    /** Wikimedia (our bean photos) rejects the default "okhttp/x.y" User-Agent with HTTP 403. */
    private const val USER_AGENT = "BrewLab/1.0 (Android; university course project)"

    /** Unknown JSON fields are skipped, so the server can add fields without crashing the app. */
    val json = Json { ignoreUnknownKeys = true }

    /** Shared base client: short timeouts so an offline Sync fails fast, plus our User-Agent. */
    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
            }
            .build()
    }

    /** API client = base client + request/response logging in Logcat (tag "okhttp.OkHttpClient"). */
    private val apiHttpClient: OkHttpClient by lazy {
        httpClient.newBuilder()
            .addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
            .build()
    }

    val api: BrewLabApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(apiHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(BrewLabApiService::class.java)
    }
}
