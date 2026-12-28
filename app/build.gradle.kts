plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
}

android {
    namespace = "com.viberoom.app"
    compileSdk = 35

    signingConfigs {
        create("lumiroomDebug") {
            storeFile = file("../keystore/lumiroom.keystore")
            storePassword = "lumiroom123"
            keyAlias = "lumiroom"
            keyPassword = "lumiroom123"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("lumiroomDebug")
        }
    }

    defaultConfig {
        applicationId = "com.viberoom.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"
        buildConfigField("String", "LIVEKIT_TOKEN_URL", "\"http://10.0.2.2:3001/livekit/token\"")
        buildConfigField("String", "LIVEKIT_WS_URL", "\"ws://10.0.2.2:7880\"")
        buildConfigField("String", "API_URL", "\"http://10.0.2.2:3001\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.navigation:navigation-compose:2.8.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
