package com.yosrhammami.socialclub.core.util

import android.util.Log
import com.yosrhammami.socialclub.domain.monitoring.ErrorMonitor
import timber.log.Timber

/**
 * Release Timber tree: warnings and errors become breadcrumbs attached to the next report
 * (specs/monitoring AC9). Below WARN is dropped: too frequent to help explain a report (AC11).
 *
 * Never calls recordException, even when a throwable is logged: reports are created only where an
 * error is reported directly, so ErrorMonitor stays the single entry point and a logged error isn't
 * reported twice (AC10).
 */
class CrashlyticsTree(
    private val errorMonitor: ErrorMonitor
) : Timber.Tree() {

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (priority < Log.WARN) return
        errorMonitor.log(message)
    }
}