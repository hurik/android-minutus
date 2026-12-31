// The build plan of the app: tools, Android versions and libraries.
plugins {
    id("com.android.application") version "9.5.3"               // builds the app (Kotlin is included)
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"   // Compose: write the UI directly in Kotlin
}

android {
    namespace = "de.andreasgiemza.minutus"

    // The Android version used for building
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "de.andreasgiemza.minutus"
        minSdk = 26        // runs on Android 8 and newer
        targetSdk = 37     // made for Android 17
        versionCode = 1    // goes up by 1 with every new version, so that Android recognizes an update
        versionName = "1.0.0"
    }

    // If you ever publish the app in the Play Store: always include all languages
    bundle { language { enableSplit = false } }
}

dependencies {
    // The BOM makes sure that all Compose libraries fit together
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")         // ready-made parts: buttons, cards, menus …
    implementation("androidx.activity:activity-compose:1.13.1")    // connects Android with Compose
}
