plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.nox.keyboard.core"
    compileSdk = providers.gradleProperty("NOX_COMPILE_SDK").get().toInt()

    defaultConfig {
        minSdk = providers.gradleProperty("NOX_MIN_SDK").get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(libs.kotlin.stdlib)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.android)
    api(libs.kotlinx.serialization.json)

    api(libs.androidx.core.ktx)
    api(libs.androidx.annotation)
    api(libs.androidx.lifecycle.runtime.ktx)

    // Structured local storage (Room)
    api(libs.androidx.room.runtime)
    api(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Key-value preferences (DataStore)
    api(libs.androidx.datastore.preferences)

    // Background tasks (WorkManager)
    api(libs.androidx.work.runtime.ktx)

    // Google Play Billing
    api(libs.play.billing.ktx)

    // Secure REST API foundation
    api(libs.okhttp)
    implementation(libs.okhttp.logging)
    api(libs.retrofit)
    api(libs.retrofit.kotlinx.serialization)

    // Unit testing
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.work.testing)
}
