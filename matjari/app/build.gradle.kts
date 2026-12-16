plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.matjari.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.matjari.app"
        minSdk = 26
        targetSdk = 34
        versionCode = (project.findProperty("vcode") as String?)?.toIntOrNull() ?: 1
        versionName = "1.0.0"
    }
    signingConfigs {
        // مفتاح توقيع ثابت: نفس الـ SHA-1 في كل بناء (مطلوب لتسجيل الدخول بجوجل)
        getByName("debug") {
            storeFile = file("../keystore/matjari-debug.jks")
            storePassword = "android"
            keyAlias = "matjari"
            keyPassword = "android"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
}
