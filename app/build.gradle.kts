plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.void_eth.voidtoolkit"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "37.0.0"
    ndkVersion = "27.0.12077973"

    defaultConfig {
        applicationId = "io.github.void_eth.voidtoolkit"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.0.1"
        vectorDrawables { useSupportLibrary = true }

        // Native code for the Flutter TLS bypass (pattern scan + inline hook).
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
        }
        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17", "-fvisibility=hidden", "-O2")
                arguments += listOf("-DANDROID_STL=c++_static")
            }
        }
    }

    // One shared key so every build, local or CI, installs over the last one.
    // Set VOID_KEYSTORE (+ VOID_KEYSTORE_PASSWORD, VOID_KEY_ALIAS,
    // VOID_KEY_PASSWORD) to sign release builds with a private key instead.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            val keystore = System.getenv("VOID_KEYSTORE")
            if (keystore.isNullOrBlank()) {
                initWith(getByName("debug"))
            } else {
                storeFile = file(keystore)
                storePassword = System.getenv("VOID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("VOID_KEY_ALIAS")
                keyPassword = System.getenv("VOID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            // Debug builds run Compose without optimizations and stutter.
            // Install the release APK to judge smoothness.
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/jni/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // Legacy packaging extracts the .so to a real file, so the module can
        // System.load it by absolute path from inside a hooked app's process.
        jniLibs {
            useLegacyPackaging = true
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kyant.backdrop)
    implementation(libs.kyant.shapes)

    // Loads GitHub avatars on the Credits screen.
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Talks to LSPosed from the app: scope requests and remote preferences.
    implementation(libs.libxposed.service)

    // Modern Xposed API (provided by the LSPosed framework at runtime).
    compileOnly(libs.libxposed.api)
    compileOnly(libs.libxposed.annotation)
}
