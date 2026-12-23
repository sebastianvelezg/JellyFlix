import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Optional: a file `keystore.properties` next to settings.gradle.kts (never committed) with storeFile, storePassword, keyAlias and
// keyPassword makes `assembleRelease` sign with your own key. Without it the release build is signed with the debug key.
val keystoreFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
}

android {
    namespace = "app.jellyflix.tv"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "app.jellyflix.tv"
        // Google TV on the TCL C6K runs Android 12 or newer; 28 keeps older boxes working too.
        minSdk = 28
        targetSdk = 37
        versionCode = 35
        versionName = "2.4.0"
        // The tests that start the app on a device or an emulator (src/androidTest); the CI runs them on an emulator.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        // The app speaks English and Spanish only; the libraries' other languages are dead weight.
        localeFilters += listOf("en", "es", "pt", "fr", "de")
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("own") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // A development build installs beside the release app on the same TV or emulator, each with its own sign-in.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            // Your own key when keystore.properties exists (so updates install over each other on any TV); otherwise the debug key,
            // which gives an APK that can be installed with adb at once.
            signingConfig = signingConfigs.getByName(if (keystoreFile.exists()) "own" else "debug")
            optimization {
                enable = true
                keepRules {
                    files.add(project.file("proguard-rules.pro"))
                }
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // The real org.json, because the one inside the Android jar only throws when run on a computer.
    testImplementation("org.json:json:20260814")

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.tvprovider) // the "Continue watching" row on the Google TV home screen
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.compose.material3) // text fields (TV Material has none)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.session)
    // Puts the baseline profile (src/main/baseline-prof.txt) to work on a TV that got the app by sideloading, where nothing else would.
    implementation(libs.androidx.profileinstaller)
    // The network side of the players: OkHttp (already in the app through Coil and the Jellyfin SDK) takes the sign-in token off a request that a redirect
    // sends to another host, which the data source that comes with Media3 does not.
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.androidx.media3.ui)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(libs.jellyfin.core)
    // The Jellyfin SDK logs through slf4j, which Android does not ship. Nothing here reads those logs, so they go nowhere.
    implementation(libs.slf4j.api)
    implementation(libs.slf4j.nop)
    implementation(libs.kotlinx.coroutines.android)
    // Draws the QR code of a Match invitation (it makes the picture on the device; nothing is sent anywhere).
    implementation(libs.zxing.core)
}
