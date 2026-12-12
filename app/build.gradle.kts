import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val configuredAccountUrl = providers.gradleProperty("accountApiUrl").orNull?.trim()
val accountUrl = configuredAccountUrl?.takeIf { it.isNotEmpty() }?.let { value ->
    val url = URI(value)
    require(url.host != null && url.userInfo == null && url.query == null && url.fragment == null &&
        (url.scheme == "https" || (url.scheme == "http" && url.host in setOf("10.0.2.2", "127.0.0.1", "localhost")))) {
        "accountApiUrl must be an HTTPS URL or a debug loopback HTTP URL."
    }
    url.toASCIIString().trimEnd('/') + "/"
}

android {
    namespace = "com.example.marscolonymanager"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.marscolonymanager"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "5.0"
    }

    buildTypes {
        debug {
            buildConfigField("String", "ACCOUNT_API_URL", "\"${accountUrl ?: "http://10.0.2.2:8787/"}\"")
        }
        release {
            val releaseAccountUrl = accountUrl?.takeIf { it.startsWith("https://") }.orEmpty()
            buildConfigField("String", "ACCOUNT_API_URL", "\"$releaseAccountUrl\"")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.work.runtime)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.lifecycle.viewmodel.savedstate)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    debugImplementation(libs.androidx.compose.ui.tooling)
}
