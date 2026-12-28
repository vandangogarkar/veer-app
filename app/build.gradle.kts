plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    signingConfigs {
        getByName("debug") { storeFile = file("debug.keystore") }
    }
    namespace = "com.veer.kids"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.veer.kids"
        minSdk = 26
        targetSdk = 35
        versionCode = 100
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}
