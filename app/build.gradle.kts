import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Upload key for Google Play, created by scripts/create-upload-key.ps1. Never committed.
val uploadKey = rootProject.file("keys/upload.properties").takeIf { it.exists() }
    ?.let { file -> Properties().apply { file.inputStream().use(::load) } }

android {
    namespace = "com.ald.sakuai"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"
    ndkVersion = "30.0.16248370"

    defaultConfig {
        applicationId = "com.ald.sakuai"
        minSdk = 31 // Build.SOC_MODEL
        targetSdk = 37
        versionCode = 21
        versionName = "0.15.3"
        buildConfigField("boolean", "PLAY", "false")

        ndk {
            abiFilters += "arm64-v8a"
        }
        externalNativeBuild {
            cmake {
                // Always optimized: a debug build of llama.cpp is many times slower.
                arguments += "-DCMAKE_BUILD_TYPE=Release"
            }
        }
    }

    signingConfigs {
        if (uploadKey != null) create("upload") {
            storeFile = rootProject.file(uploadKey.getProperty("storeFile"))
            storePassword = uploadKey.getProperty("password")
            keyAlias = uploadKey.getProperty("alias")
            keyPassword = uploadKey.getProperty("password")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
        // Google Play variant: no all-files access, no uncensored model. See docs/PLAY-STORE.md.
        create("play") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.findByName("upload")
            buildConfigField("boolean", "PLAY", "true")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.31.6"
        }
    }

    // ggml loads its CPU backends from the native library folder, so they must be extracted on install.
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        // Compressed dex keeps the APK small enough to send to a phone as one file.
        dex {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.viewmodel.compose)
    implementation(libs.serialization.json)
    implementation(libs.pdfbox)
    implementation(libs.jsoup)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    testImplementation(libs.junit)
}
