import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

val keystorePropertiesFile = rootProject.file("key.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.nox.keyboard"
    compileSdk = providers.gradleProperty("NOX_COMPILE_SDK").get().toInt()

    defaultConfig {
        applicationId = "com.nox.keyboard"
        minSdk = providers.gradleProperty("NOX_MIN_SDK").get().toInt()
        targetSdk = providers.gradleProperty("NOX_TARGET_SDK").get().toInt()
        versionCode = providers.gradleProperty("NOX_VERSION_CODE").get().toInt()
        versionName = providers.gradleProperty("NOX_VERSION_NAME").get()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val storeFilePath = keystoreProperties.getProperty("storeFile")
            if (!storeFilePath.isNullOrBlank()) {
                storeFile = file(storeFilePath)
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    flavorDimensions += "environment"
    productFlavors {
        create("dev") {
            dimension = "environment"
            // Package name must remain strictly com.nox.keyboard across all variants.
            versionNameSuffix = "-dev"
            buildConfigField("String", "NOX_ENVIRONMENT", "\"dev\"")
            buildConfigField("String", "API_BASE_URL", "\"https://dev-api.noxstudios.io/v1/\"")
            buildConfigField("boolean", "ENABLE_VERBOSE_LOGGING", "true")
            resValue("string", "app_name", "Nox Keyboard (Dev)")
        }
        create("prod") {
            dimension = "environment"
            buildConfigField("String", "NOX_ENVIRONMENT", "\"prod\"")
            buildConfigField("String", "API_BASE_URL", "\"https://api.noxstudios.io/v1/\"")
            buildConfigField("boolean", "ENABLE_VERBOSE_LOGGING", "false")
            resValue("string", "app_name", "Nox Keyboard")
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            isDebuggable = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":ime"))
    implementation(project(":engine"))
    implementation(project(":languages"))
    implementation(project(":themes"))
    implementation(project(":ai"))
    implementation(project(":clipboard"))
    implementation(project(":voice"))
    implementation(project(":security"))

    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // When Flutter Add-to-App is initialized via `flutter pub get` in ../flutter_app,
    // `:flutter` is automatically registered by settings.gradle.kts.
    if (findProject(":flutter") != null) {
        implementation(project(":flutter"))
    }

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
