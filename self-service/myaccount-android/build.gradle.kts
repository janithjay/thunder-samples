import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// config.properties: where the app's ThunderID server is. brand.properties: how the app looks before the
// server's design arrives, and what Android shows outside the app (name, icon, splash screen).
fun loadProperties(name: String): Properties =
    Properties().apply {
        val file = rootProject.file(name)
        if (file.exists()) file.inputStream().use { load(it) }
    }

val config = loadProperties("config.properties")
val brand = loadProperties("brand.properties")

fun config(key: String): String = config.getProperty(key) ?: System.getenv(key) ?: ""

fun brand(
    key: String,
    default: String,
): String = brand.getProperty(key)?.takeIf { it.isNotBlank() } ?: default

val brandPrimary = brand("BRAND_PRIMARY", "#5F6368")
val brandBackground = brand("BRAND_BACKGROUND", "#FAFAFA")
val brandPrimaryDark = brand("BRAND_PRIMARY_DARK", brandPrimary)
val brandBackgroundDark = brand("BRAND_BACKGROUND_DARK", "#121212")

android {
    namespace = "dev.thunderid.myaccount"
    compileSdk = 34

    defaultConfig {
        applicationId = brand("APPLICATION_ID", "dev.thunderid.myaccount")
        minSdk = 26
        targetSdk = 34
        versionCode = brand("VERSION_CODE", "1").toInt()
        versionName = brand("VERSION_NAME", "1.0.0")

        buildConfigField("String", "THUNDERID_BASE_URL", "\"${config("THUNDERID_BASE_URL")}\"")
        buildConfigField("String", "THUNDERID_APPLICATION_ID", "\"${config("THUNDERID_APPLICATION_ID")}\"")
        buildConfigField("String", "THUNDERID_CLIENT_ID", "\"${config("THUNDERID_CLIENT_ID")}\"")
        val accountAppId = config("THUNDERID_MY_ACCOUNT_APPLICATION_ID").ifBlank { config("THUNDERID_APPLICATION_ID") }
        buildConfigField("String", "THUNDERID_MY_ACCOUNT_APPLICATION_ID", "\"$accountAppId\"")
        buildConfigField("String", "BRAND_PRIMARY", "\"$brandPrimary\"")
        buildConfigField("String", "BRAND_BACKGROUND", "\"$brandBackground\"")
        buildConfigField("String", "BRAND_PRIMARY_DARK", "\"$brandPrimaryDark\"")
        buildConfigField("String", "BRAND_BACKGROUND_DARK", "\"$brandBackgroundDark\"")

        resValue("string", "app_name", brand("APP_NAME", "My Account"))
        // A federated sign-in, such as with Google, returns to the app on this scheme.
        manifestPlaceholders["redirectScheme"] = brand("APPLICATION_ID", "dev.thunderid.myaccount").lowercase()
        resValue("color", "brand_primary", brandPrimary)
        resValue("color", "brand_background", brandBackground)
        resValue("color", "brand_background_dark", brandBackgroundDark)
        resValue("color", "brand_launcher_background", brand("LAUNCHER_BACKGROUND", brandPrimary))
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("dev.thunderid:android")

    val composeBom = platform("androidx.compose:compose-bom:2024.02.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("io.coil-kt:coil-svg:2.6.0")
}
