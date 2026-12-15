package com.yosrhammami.socialclub.core.util

import com.yosrhammami.socialclub.domain.monitoring.ErrorMonitor
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

/**
 * T14 · Core · Covers AC9, AC10, AC11 (specs/monitoring)
 *
 * The tree is driven through Timber's public Tree API (d / w / e), the same calls Timber
 * makes once the tree is planted, so no global Timber state is touched by these tests.
 */
class CrashlyticsTreeTest {

    private val errorMonitor: ErrorMonitor = mockk(relaxed = true)
    private val tree = CrashlyticsTree(errorMonitor)

    // AC11: debug logs are too frequent to be useful as breadcrumbs.
    @Test
    fun `a DEBUG log is not sent to the error monitor`() {
        tree.d("Screen opened")

        verify(exactly = 0) { errorMonitor.log(any()) }
    }

    // AC9: a warning becomes exactly one breadcrumb.
    @Test
    fun `a WARN log is sent once to the error monitor as a breadcrumb`() {
        tree.w("Slow response from server")

        verify(exactly = 1) { errorMonitor.log("Slow response from server") }
    }

    // AC10: only a direct report creates a report; logging the same error must not create a second one.
    @Test
    fun `an ERROR log with a throwable never records an exception`() {
        tree.e(IllegalStateException("boom"), "Error signing in")

        verify(exactly = 0) { errorMonitor.recordException(any()) }
    }

    // AC12: Timber appends the stack trace to the message; the exception's text could hold personal data (C3).
    @Test
    fun `an ERROR log with a throwable sends only the message, without the stack trace`() {
        tree.e(IllegalStateException("alice@example.com not found"), "Error signing in")

        verify(exactly = 1) { errorMonitor.log("Error signing in") }
    }
}
