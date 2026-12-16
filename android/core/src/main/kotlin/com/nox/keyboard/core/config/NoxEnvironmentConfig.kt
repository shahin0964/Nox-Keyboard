package com.nox.keyboard.core.config

enum class NoxBuildEnvironment(val id: String) {
    DEVELOPMENT("dev"),
    PRODUCTION("prod");

    companion object {
        fun fromId(id: String): NoxBuildEnvironment =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PRODUCTION
    }
}

/**
 * Centralized runtime configuration supplied by the application module's BuildConfig.
 */
data class NoxEnvironmentConfig(
    val environment: NoxBuildEnvironment,
    val versionName: String,
    val versionCode: Int,
    val apiBaseUrl: String,
    val enableVerboseLogging: Boolean,
    val isDebugBuild: Boolean,
) {
    init {
        require(apiBaseUrl.startsWith("https://")) {
            "Nox API base URL must use HTTPS for transport security."
        }
    }
}
