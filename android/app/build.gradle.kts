plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.phantomghost.ai"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.phantomghost.ai"
        minSdk = 26
        targetSdk = 36

    ndk {
        abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
    }
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        compose = true
    }

    ndkVersion = "27.2.12479018"

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.00"))
    implementation("androidx.activity:activity-compose:1.12.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")

    // Kotlin 2.2.21-compatible LiteRT-LM release; upgrade only with a coordinated Kotlin toolchain update.
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.16.1")

    // Pinned sherpa-onnx Android runtime AAR is fetched and SHA-256 verified by CI.
    implementation(files("libs/sherpa-onnx-2.0.3.aar"))
    implementation("org.apache.commons:commons-compress:1.27.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
