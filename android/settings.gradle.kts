pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "NoxKeyboard"

include(
    ":app",
    ":core",
    ":ime",
    ":engine",
    ":languages",
    ":themes",
    ":ai",
    ":clipboard",
    ":voice",
    ":security"
)

// Optional Flutter Add-to-App integration:
// When `flutter pub get` is executed inside ../flutter_app, Flutter generates
// ../flutter_app/.android/include_flutter.groovy for embedding the companion UI.
val flutterIncludeScript = file("../flutter_app/.android/include_flutter.groovy")
if (flutterIncludeScript.exists()) {
    apply(from = flutterIncludeScript)
}
