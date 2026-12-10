import java.util.Properties

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("com.android.application") version "8.2.2"
        id("org.jetbrains.kotlin.android") version "1.9.22"
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MyAccount"

// The app builds the ThunderID Android SDK from source: the copy bundled in thunderid-sdk/, which has the SDK
// behavior the app needs that is newer than the SDK's latest release. THUNDERID_ANDROID_SDK_PATH in
// config.properties builds against another checkout of https://github.com/thunder-id/android-sdks instead.
val config = Properties().apply {
    val file = file("config.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val sdkPath: String =
    (config.getProperty("THUNDERID_ANDROID_SDK_PATH") ?: System.getenv("THUNDERID_ANDROID_SDK_PATH"))
        ?.takeIf { it.isNotBlank() } ?: "thunderid-sdk"
require(file(sdkPath).resolve("build.gradle.kts").exists()) {
    "No ThunderID Android SDK at $sdkPath. Leave THUNDERID_ANDROID_SDK_PATH unset to use the bundled one."
}

includeBuild(sdkPath) {
    name = "android"
    dependencySubstitution {
        substitute(module("dev.thunderid:android")).using(project(":"))
    }
}
