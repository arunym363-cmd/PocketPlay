plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.pocketplay.arcade"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pocketplay.arcade"
        minSdk = 26
        targetSdk = 28 // Android 9 (Vivo Y15) - direct /sdcard/Download access without Scoped Storage friction
        versionCode = 1
        versionName = "1.0.0"

        ndk {
            // Vivo Y15 (MediaTek Helio P22) supports arm64-v8a and armeabi-v7a
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    signingConfigs {
        create("release") {
            // Configure your custom keystore in keystore.properties or Android Studio Build > Generate Signed Bundle / APK
            storeFile = file(System.getenv("POCKETPLAY_KEYSTORE_PATH") ?: "release.keystore")
            storePassword = System.getenv("POCKETPLAY_KEYSTORE_PASS") ?: ""
            keyAlias = System.getenv("POCKETPLAY_KEY_ALIAS") ?: ""
            keyPassword = System.getenv("POCKETPLAY_KEY_PASS") ?: ""
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
    }

    androidResources {
        // Keep compressed runtime archive uncompressed in APK for faster streaming extraction
        noCompress += listOf("xz", "tar", "tzst")
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Streaming .tar.xz extraction for bundled runtime environment
    implementation("org.apache.commons:commons-compress:1.26.1")
    implementation("org.tukaani:xz:1.9")
}
