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
        /*
        Timber has already appended the throwable's stack trace to `message`; it starts with
        t.toString(). Only the text before it is sent: the exception's own text could hold personal
        data (C3, AC12). Cutting at t.toString() rather than "\n" + t.toString() also covers an empty
        message, where Timber sends the stack trace alone: the breadcrumb is then empty, never the trace.
         */
        val breadcrumb = if (t == null) message else message.substringBefore(t.toString()).trimEnd()
        errorMonitor.log(breadcrumb)
    }
}