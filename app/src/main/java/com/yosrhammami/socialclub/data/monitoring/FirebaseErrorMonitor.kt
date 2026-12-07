package com.yosrhammami.socialclub.data.monitoring

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.yosrhammami.socialclub.domain.monitoring.ErrorMonitor
import javax.inject.Inject

/**
 * [ErrorMonitor] backed by Firebase Crashlytics: the only class that knows
 * about Crashlytics, so the rest of the app depends on the domain contract.
 *
 * [FirebaseCrashlytics] is injected rather than read with `getInstance()`
 * inside each method, so a test can pass a mock and verify the delegation.
 */
class FirebaseErrorMonitor @Inject constructor(
    private val crashlytics: FirebaseCrashlytics,
) : ErrorMonitor {

    override fun recordException(throwable: Throwable) {
        crashlytics.recordException(throwable)
    }

    override fun setUserId(userId: String?) {
        // Crashlytics has no "clear user" call and its setUserId takes a
        // non-null String: an empty string is the documented way to unset it
        // (e.g. on logout), so later crashes aren't tied to the previous user.
        crashlytics.setUserId(userId ?: "")
    }

    override fun setCustomKey(key: String, value: String) {
        crashlytics.setCustomKey(key, value)
    }

    override fun log(message: String) {
        crashlytics.log(message)
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        crashlytics.isCrashlyticsCollectionEnabled = enabled
    }
}