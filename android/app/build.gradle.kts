// AR-OBD2 — App modülü (Android APK) v2.0.0
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.arobd2.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.arobd2.app"
        // v3.3.2 — WindowInsets çakışma düzeltmesi + sürüm etiketi
        versionCode = 49
        versionName = "3.3.2"
        minSdk = 26
        targetSdk = 35
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        create("release") {
            // Depoda sabit keystore: android/ar-obd2-release.jks
            val ks = rootProject.file("ar-obd2-release.jks")
            if (ks.exists()) {
                storeFile = ks
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: "arobd2pass"
                keyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: "arobd2"
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: "arobd2pass"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (rootProject.file("ar-obd2-release.jks").exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.1")
    // Bluetooth (Android 12+ BLE/SPP izinleri) + USB serial + güncelleme
    implementation("com.github.mik3y:usb-serial-for-android:3.8.0")
    implementation("org.json:json:20240303")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
