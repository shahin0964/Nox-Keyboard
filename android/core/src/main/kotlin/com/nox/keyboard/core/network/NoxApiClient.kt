package com.nox.keyboard.core.network

import com.nox.keyboard.core.config.NoxEnvironmentConfig
import com.nox.keyboard.core.config.NoxIdentity
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Secure REST API foundation for future opt-in cloud features (language pack catalog, updates).
 * Enforces HTTPS/MODERN_TLS and contains zero third-party BaaS/Firebase dependencies.
 */
object NoxApiClientFactory {

    private val defaultJson: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    fun createOkHttpClient(config: NoxEnvironmentConfig): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("X-Nox-App", NoxIdentity.PACKAGE_NAME)
                    .header("X-Nox-Version", config.versionName)
                    .header("X-Nox-Env", config.environment.id)
                    .build()
                chain.proceed(request)
            }

        if (config.enableVerboseLogging && config.isDebugBuild) {
            val logger = HttpLoggingInterceptor().apply {
                redactHeader("Authorization")
                redactHeader("Cookie")
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logger)
        }

        return builder.build()
    }

    fun createRetrofit(
        config: NoxEnvironmentConfig,
        okHttpClient: OkHttpClient = createOkHttpClient(config),
    ): Retrofit {
        val normalizedBaseUrl = if (config.apiBaseUrl.endsWith("/")) {
            config.apiBaseUrl
        } else {
            "${config.apiBaseUrl}/"
        }

        return Retrofit.Builder()
            .baseUrl(normalizedBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(defaultJson.asConverterFactory("application/json".toMediaType()))
            .build()
    }
}
