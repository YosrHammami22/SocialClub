package com.yosrhammami.socialclub

import android.app.Application
import com.yosrhammami.socialclub.core.util.CrashlyticsTree
import com.yosrhammami.socialclub.domain.monitoring.ErrorMonitor
import com.yosrhammami.socialclub.domain.repository.AuthRepository
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import timber.log.Timber

@HiltAndroidApp
class SocialClubApp : Application() {

    // Field injection: Android constructs the Application itself, so (like
    // MainActivity) constructor injection isn't possible here. Hilt fills
    // @Inject fields during super.onCreate(), so it's usable right after it.
    @Inject
    lateinit var errorMonitor: ErrorMonitor

    @Inject
    lateinit var authRepository: AuthRepository

    override fun onCreate() {
        super.onCreate()
        // The single debug/release switch for logging: Logcat in debug; in release only warnings
        // and errors leave the device, as breadcrumbs for the next report (monitoring AC9, AC11).
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        } else {
            Timber.plant(CrashlyticsTree(errorMonitor))
        }

        // The manifest turns collection off by default (opt-in), so nothing is
        // sent before this line runs. Enabled only for non-debug builds, so
        // development crashes don't pollute the Crashlytics dashboard.
        // TODO: remplacer par le consentement RGPD utilisateur
        errorMonitor.setCollectionEnabled(!BuildConfig.DEBUG)
        // Lets the dashboard filter reports by build type (e.g. a future
        // "staging" type) without guessing from the version name.
        errorMonitor.setCustomKey("build_type", BuildConfig.BUILD_TYPE)
        // A user still signed in from a previous launch goes through no sign-in, so the UID is set
        // here too: the docs don't guarantee Crashlytics keeps it between launches (monitoring AC8).
        authRepository.currentUserUid()?.let { uid -> errorMonitor.setUserId(uid) }
    }
}
