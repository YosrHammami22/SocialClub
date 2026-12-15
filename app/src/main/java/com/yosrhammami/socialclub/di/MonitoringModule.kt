package com.yosrhammami.socialclub.di

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.yosrhammami.socialclub.data.monitoring.FirebaseErrorMonitor
import com.yosrhammami.socialclub.domain.monitoring.ErrorMonitor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MonitoringModule {

    // @Binds: FirebaseErrorMonitor already has an @Inject constructor, Hilt only
    // needs to know it is the implementation behind ErrorMonitor (same pattern
    // as LoggingModule). @Singleton: one shared reporter for the whole app,
    // so user ID / custom keys set in one place apply to every later report.
    @Binds
    @Singleton
    abstract fun bindErrorMonitor(impl: FirebaseErrorMonitor): ErrorMonitor

    companion object {
        // @Provides: FirebaseCrashlytics is a third-party class with no @Inject
        // constructor (obtained via getInstance()), so Hilt can't build it on
        // its own. Without this, FirebaseErrorMonitor's constructor can't be
        // satisfied. A companion object lets @Provides live next to the
        // abstract @Binds in a single module.
        @Provides
        @Singleton
        fun provideFirebaseCrashlytics(): FirebaseCrashlytics = FirebaseCrashlytics.getInstance()
    }
}
