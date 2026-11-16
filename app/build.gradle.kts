plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.nielsync.appdefaults"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nielsync.appdefaults"
        minSdk = 26
        targetSdk = 36
        // Bumping `appVersion` is all that's ever needed: the versionCode is
        // derived automatically (1.2.3 → 10203), no separate build number.
        val appVersion = "1.0.2"
        versionName = appVersion
        versionCode = appVersion
            .split('.')
            .map { it.toInt() }
            .fold(0) { acc, part -> acc * 100 + part }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Keeps local release builds installable without a signing setup
            // (same convention as the other NielSync apps).
            signingConfig = signingConfigs.getByName("debug")
            // Machine convention: arm64-v8a-only release APKs. The app has no
            // native code today (no-op filter) but keeps future native
            // dependencies constrained to arm64.
            ndk {
                abiFilters += "arm64-v8a"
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
