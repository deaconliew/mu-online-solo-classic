	plugins {
    id("com.android.application")
}

android {
    namespace = "com.deaconliew.mu"
    compileSdk = 35

    androidResources {
    noCompress += listOf("data", "wasm")
}

    defaultConfig {
        applicationId = "com.deaconliew.mu"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    sourceSets {
        getByName("main") {
            assets.srcDirs("../../web")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("org.nanohttpd:nanohttpd:2.3.1")
}
