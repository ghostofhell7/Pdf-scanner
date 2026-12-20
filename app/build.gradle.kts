import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Kunci debug tetap (agar update APK bisa menimpa versi lama)
val keyB64 = rootProject.file("debug.keystore.b64")
val fixedKey = File(rootProject.projectDir, "app/build/fixed-debug.keystore")
if (keyB64.exists()) {
    fixedKey.parentFile.mkdirs()
 fixedKey.writeBytes(Base64.getMimeDecoder().decode(keyB64.readText().trim()))   
}

android {
    namespace = "com.example.pdfscanner"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.pdfscanner"
        minSdk = 29
        targetSdk = 34
        versionCode = 2
        versionName = "2.0"
    }

    signingConfigs {
        getByName("debug") {
            if (fixedKey.exists()) {
                storeFile = fixedKey
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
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
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Scanner dokumen Google (deteksi tepi, crop, filter, output PDF)
    implementation("com.google.android.gms:play-services-mlkit-document-scanner:16.0.0-beta1")
    // OCR teks (Latin/Indonesia), model ikut dalam aplikasi
    implementation("com.google.mlkit:text-recognition:16.0.0")
    implementation("com.google.android.gms:play-services-tasks:18.2.0")

    // Gabung/pisah/kunci PDF, watermark, tanda tangan, teks PDF
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    // Akses folder cadangan (Google Drive, dll.) lewat Storage Access Framework
    implementation("androidx.documentfile:documentfile:1.0.1")
}
