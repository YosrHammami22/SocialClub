package com.yosrhammami.socialclub

import android.app.Application
import com.yosrhammami.socialclub.domain.monitoring.ErrorMonitor
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import javax.inject.Inject

@HiltAndroidApp
class SocialClubApp: Application() {

    // Field injection: Android constructs the Application itself, so (like
    // MainActivity) constructor injection isn't possible here. Hilt fills
    // @Inject fields during super.onCreate(), so it's usable right after it.
    @Inject
    lateinit var errorMonitor: ErrorMonitor

    override fun onCreate() {
        super.onCreate()
        // The single debug/release switch for logging: in release no Tree is planted,
        // so every Logger call is a no-op. A crash-reporting Tree could be planted here later.
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        // The manifest turns collection off by default (opt-in), so nothing is
        // sent before this line runs. Enabled only for non-debug builds, so
        // development crashes don't pollute the Crashlytics dashboard.
        // TODO: remplacer par le consentement RGPD utilisateur
        errorMonitor.setCollectionEnabled(!BuildConfig.DEBUG)
        // Lets the dashboard filter reports by build type (e.g. a future
        // "staging" type) without guessing from the version name.
        errorMonitor.setCustomKey("build_type", BuildConfig.BUILD_TYPE)
    }
}