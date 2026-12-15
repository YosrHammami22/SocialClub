package com.yosrhammami.socialclub.domain.monitoring

/**
 * Reports errors to a crash/error monitoring backend.
 *
 * Why an interface in `domain` with no Firebase import: callers (ViewModels,
 * use cases, a release Timber Tree) depend on this contract, not on
 * Crashlytics. That keeps them unit-testable with a fake/mock (same reasoning
 * as [com.yosrhammami.socialclub.core.util.Logger]) and leaves the domain
 * layer platform-agnostic for a possible KMP phase. The Crashlytics-backed
 * implementation belongs in `data`, bound with Hilt.
 */
interface ErrorMonitor {
    fun recordException(throwable: Throwable)
    fun setUserId(userId: String?)
    fun setCustomKey(key: String, value: String)
    fun log(message: String)
    fun setCollectionEnabled(enabled: Boolean)
}
