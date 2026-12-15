// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false

    // ... other plugins like android-application, kotlin-android
    alias(libs.plugins.hilt.android) apply false
    //  the serialization plugin
    alias(libs.plugins.kotlin.serialization)  version "1.9.0" apply false
    id("com.google.gms.google-services") version "4.5.0" apply false     // Add the dependency for the Google services Gradle plugin
    id("com.google.firebase.crashlytics") version "3.0.8" apply false
    // Applied (not "apply false"): Spotless is configured once here, for the whole repo.
    alias(libs.plugins.spotless)


}

// One root config covers every module (today only :app), so a future module split needs no change here.
// ktlint reads its rules from the root .editorconfig.
spotless {
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("**/*.kts")
        targetExclude("**/build/**")
        ktlint(libs.versions.ktlint.get())
    }
}
