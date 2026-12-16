plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.nox.keyboard.engine"
    compileSdk = providers.gradleProperty("NOX_COMPILE_SDK").get().toInt()

    defaultConfig {
        minSdk = providers.gradleProperty("NOX_MIN_SDK").get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":languages"))
    implementation(project(":security"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
