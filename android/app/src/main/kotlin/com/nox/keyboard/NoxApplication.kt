package com.nox.keyboard

import android.app.Application
import com.nox.keyboard.core.config.NoxBuildEnvironment
import com.nox.keyboard.core.config.NoxEnvironmentConfig
import com.nox.keyboard.core.network.NoxApiClientFactory
import com.nox.keyboard.core.storage.NoxDatabase
import com.nox.keyboard.core.storage.NoxPreferencesStore
import com.nox.keyboard.core.storage.noxDataStore
import com.nox.keyboard.core.work.NoxWorkScheduler
import retrofit2.Retrofit

/**
 * Lightweight, explicit dependency container for Nox Keyboard's native foundation.
 */
class NoxServiceContainer(application: Application) {
    val environmentConfig: NoxEnvironmentConfig = NoxEnvironmentConfig(
        environment = NoxBuildEnvironment.fromId(BuildConfig.NOX_ENVIRONMENT),
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        apiBaseUrl = BuildConfig.API_BASE_URL,
        enableVerboseLogging = BuildConfig.ENABLE_VERBOSE_LOGGING,
        isDebugBuild = BuildConfig.DEBUG,
    )

    val preferencesStore: NoxPreferencesStore by lazy {
        NoxPreferencesStore(application.noxDataStore)
    }

    val database: NoxDatabase by lazy {
        NoxDatabase.create(application)
    }

    val retrofit: Retrofit by lazy {
        NoxApiClientFactory.createRetrofit(environmentConfig)
    }

    val workScheduler: NoxWorkScheduler by lazy {
        NoxWorkScheduler(application)
    }

    val bridgeHandler: NoxPlatformBridgeImpl by lazy {
        NoxPlatformBridgeImpl(
            context = application,
            environmentConfig = environmentConfig,
        )
    }
}

class NoxApplication : Application() {

    lateinit var container: NoxServiceContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = NoxServiceContainer(this)
        container.workScheduler.schedulePeriodicMaintenance()
    }
}
