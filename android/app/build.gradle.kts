plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.chaquo.python")
}

android {
    namespace = "com.livechattranslator.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.livechattranslator.app"
        minSdk = 26 // AccessibilityService overlay APIs are reliable from API 26+
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"

        ndk {
            // Chaquopy needs at least one ABI; arm64-v8a covers the vast
            // majority of real devices. Add more (x86_64 for emulators)
            // as needed during development.
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
}

chaquopy {
    defaultConfig {
        version = "3.11"

        pip {
            // Mirrors core/requirements.txt's translation-only subset.
            // The FastAPI/uvicorn pieces are NOT needed on-device since
            // Kotlin calls the Python engine in-process, not over HTTP.
            install("argostranslate")
        }

        // Pulls in the shared translation core package so the exact
        // same engine.py used by desktop is used here -- no logic
        // duplication between platforms.
        pyc {
            src = false
        }
    }

    sourceSets {
        getByName("main") {
            srcDir("../../core") // shared translator_core/ package
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.lifecycle:lifecycle-service:2.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
