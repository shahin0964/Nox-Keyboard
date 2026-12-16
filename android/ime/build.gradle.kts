plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.nox.keyboard.ime"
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
    implementation(project(":engine"))
    implementation(project(":languages"))
    implementation(project(":themes"))
    implementation(project(":security"))
    implementation(project(":voice"))
    implementation(project(":clipboard"))
    implementation(project(":ai"))
    implementation(libs.androidx.appcompat)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
}
