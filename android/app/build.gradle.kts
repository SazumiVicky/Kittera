plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val sazumi_api_url = System.getenv("SAZUMI_API_URL").orEmpty().trim().trimEnd('/')
require(Regex("^https://[A-Za-z0-9.-]+(:[0-9]+)?(/[A-Za-z0-9._~/-]*)?$").matches(sazumi_api_url)) {
    "SAZUMI_API_URL must be a valid HTTPS address"
}

val sazumi_keystore_file = System.getenv("SAZUMI_KEYSTORE_FILE").orEmpty()

android {
    namespace = "com.sazumi.kittera"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.sazumi.kittera"
        minSdk = 24
        targetSdk = 37
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = providers.gradleProperty("sazumi_version").get()
        buildConfigField("String", "SAZUMI_API_URL", "\"$sazumi_api_url\"")
    }

    signingConfigs {
        if (sazumi_keystore_file.isNotEmpty()) {
            create("sazumi") {
                storeFile = file(sazumi_keystore_file)
                storePassword = System.getenv("SAZUMI_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("SAZUMI_KEY_ALIAS")
                keyPassword = System.getenv("SAZUMI_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("sazumi") ?: signingConfigs.getByName("debug")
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

    lint {
        checkReleaseBuilds = false
    }
}

kotlin {
    compilerOptions {
        optIn.add("androidx.compose.ui.text.ExperimentalTextApi")
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.media3:media3-common:1.11.2")
    implementation("androidx.media3:media3-exoplayer:1.11.2")
    implementation("androidx.media3:media3-transformer:1.11.2")
    implementation("androidx.media3:media3-ui:1.11.2")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("io.coil-kt.coil3:coil-compose:3.7.0")
    implementation("io.coil-kt.coil3:coil-video:3.7.0")
}
