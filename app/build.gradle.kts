plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.tok9771"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.tok9771"
        minSdk = 26
        targetSdk = 35
        versionCode = 20
        versionName = "1.19"
    }

    // CI passes TOK_KEYSTORE_PATH so published APKs are signed with the same key as
    // local builds (required for in-place updates). Without it the default debug
    // keystore is used, which is what happens during normal local development.
    val externalKeystore = System.getenv("TOK_KEYSTORE_PATH")?.let { file(it) }
    val useExternalKeystore = externalKeystore != null && externalKeystore.exists()
    if (useExternalKeystore) {
        signingConfigs {
            create("sideload") {
                storeFile = externalKeystore
                storePassword = System.getenv("TOK_KEYSTORE_PASSWORD") ?: "android"
                keyAlias = System.getenv("TOK_KEY_ALIAS") ?: "androiddebugkey"
                keyPassword = System.getenv("TOK_KEY_PASSWORD") ?: "android"
            }
        }
    }

    buildTypes {
        debug {
            if (useExternalKeystore) {
                signingConfig = signingConfigs.getByName("sideload")
            }
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (useExternalKeystore) {
                signingConfig = signingConfigs.getByName("sideload")
            }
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.compose.ui:ui:1.7.2")
    implementation("androidx.compose.ui:ui-tooling-preview:1.7.2")
    implementation("androidx.compose.material3:material3:1.3.0")
    debugImplementation("androidx.compose.ui:ui-tooling:1.7.2")
    testImplementation("junit:junit:4.13.2")
}
