plugins { id("com.android.application") }

android {
    namespace = "dev.cameronpak.muser1"
    compileSdk = 36
    defaultConfig {
        applicationId = "ca.opus.musedeskpanel"
        minSdk = 27
        targetSdk = 34
        versionCode = 7
        versionName = "0.1.6"
        testInstrumentationRunner = "dev.cameronpak.muser1.DeviceChecks"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // DeskPanel fork: pin the debug signing key to a persistent keystore so
    // every build can install as an update over the previous one (the VM's
    // default ~/.android/debug.keystore does not persist between sessions).
    signingConfigs {
        getByName("debug") {
            val pinned = file("../../toolchain/debug.keystore")
            if (pinned.exists()) {
                storeFile = pinned
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
