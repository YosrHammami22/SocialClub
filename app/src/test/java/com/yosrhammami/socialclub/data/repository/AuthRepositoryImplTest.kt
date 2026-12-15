package com.yosrhammami.socialclub.data.repository

import android.text.TextUtils
import com.google.firebase.FirebaseNetworkException
import com.yosrhammami.socialclub.data.firestore.AuthRemoteDataSource
import com.yosrhammami.socialclub.data.session.DeliberateLogoutFlag
import com.yosrhammami.socialclub.data.session.SessionManager
import com.yosrhammami.socialclub.domain.model.Attendee
import com.yosrhammami.socialclub.domain.model.AuthException
import com.yosrhammami.socialclub.domain.monitoring.ErrorMonitor
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T2 · Data · Covers AC5, AC6
 *
 * The most important decision of the Plan, locked in a test:
 *   1. mark the logout as deliberate  (AC6: no "session expired" message)
 *   2. clear the session              (AC5: nothing left for the next user)
 *   3. sign out LAST                  (never "logged out" while data is still there)
 *
 * Project rule: mock interfaces only, never concrete classes.
 * So SessionManager and DeliberateLogoutFlag are REAL objects, and only
 * AuthRemoteDataSource (an interface) is mocked.
 *
 * How the order is checked without verifyOrder: when signOut() is called,
 * the fake records what the session and the flag look like AT THAT MOMENT.
 * If someone moves signOut() before clear(), the session is still Alice
 * at that moment, and the test turns red.
 */
class AuthRepositoryImplTest {

    private val sessionManager = SessionManager()
    private val logoutFlag = DeliberateLogoutFlag()
    private val remoteDataSource: AuthRemoteDataSource = mockk()
    private val errorMonitor: ErrorMonitor = mockk(relaxed = true)

    private val repository = AuthRepositoryImpl(
        remoteDataSource = remoteDataSource,
        sessionManager = sessionManager,
        logoutFlag = logoutFlag,
        errorMonitor = errorMonitor
    )

    @Test
    fun `when signOut is called, session is already cleared and logout is marked deliberate`() =
        runTest {
            // Adapted: real setter name is setCurrentAttendee.
            sessionManager.setCurrentAttendee(mockk<Attendee>())

            var attendeeAtSignOut: Attendee? = mockk()
            var deliberateAtSignOut = false
            every { remoteDataSource.signOut() } answers {
                attendeeAtSignOut = sessionManager.currentAttendee.value
                deliberateAtSignOut = logoutFlag.consume()
            }

            repository.logout()

            verify(exactly = 1) { remoteDataSource.signOut() }
            assertNull("Session must be cleared BEFORE signOut()", attendeeAtSignOut)
            assertTrue("Logout must be marked deliberate BEFORE signOut()", deliberateAtSignOut)
        }

    // --- Error reporting: only unexpected failures reach the ErrorMonitor ---

    @Test
    fun `when account creation fails unexpectedly, the error is reported and Unknown is returned`() =
        runTest {
            val cause = IllegalStateException("boom")
            coEvery { remoteDataSource.createAccount(any(), any()) } throws cause

            val result = repository.createAccount("alice@example.com", "Secret123!")

            assertTrue(result.exceptionOrNull() is AuthException.Unknown)
            verify(exactly = 1) { errorMonitor.recordException(cause) }
        }

    @Test
    fun `when account creation fails on the network, nothing is reported and Network is returned`() =
        runTest {
            coEvery { remoteDataSource.createAccount(any(), any()) } throws
                firebaseNetworkException()

            val result = repository.createAccount("alice@example.com", "Secret123!")

            assertTrue(result.exceptionOrNull() is AuthException.Network)
            verify(exactly = 0) { errorMonitor.recordException(any()) }
        }

    @Test
    fun `when sign-in fails unexpectedly, the error is reported and SignInFailed is returned`() =
        runTest {
            val cause = IllegalStateException("boom")
            coEvery { remoteDataSource.signIn(any(), any()) } throws cause

            val result = repository.signIn("alice@example.com", "Secret123!")

            assertTrue(result.exceptionOrNull() is AuthException.SignInFailed)
            verify(exactly = 1) { errorMonitor.recordException(cause) }
        }

    @Test
    fun `when sign-in fails on the network, nothing is reported and Network is returned`() =
        runTest {
            coEvery { remoteDataSource.signIn(any(), any()) } throws firebaseNetworkException()

            val result = repository.signIn("alice@example.com", "Secret123!")

            assertTrue(result.exceptionOrNull() is AuthException.Network)
            verify(exactly = 0) { errorMonitor.recordException(any()) }
        }

    // --- AC8: reports are linked to the Auth UID, never the email ---

    @Test
    fun `when sign-in succeeds, the Auth UID is set as the user ID, not the email`() = runTest {
        coEvery { remoteDataSource.signIn(any(), any()) } returns "uid-alice"

        repository.signIn("alice@example.com", "Secret123!")

        verify(exactly = 1) { errorMonitor.setUserId("uid-alice") }
        verify(exactly = 0) { errorMonitor.setUserId("alice@example.com") }
    }

    @Test
    fun `when sign-in fails, no user ID is set`() = runTest {
        coEvery { remoteDataSource.signIn(any(), any()) } throws IllegalStateException("boom")

        repository.signIn("alice@example.com", "Secret123!")

        verify(exactly = 0) { errorMonitor.setUserId(any()) }
    }

    @Test
    fun `when account creation succeeds, the Auth UID is set as the user ID, not the email`() =
        runTest {
            coEvery { remoteDataSource.createAccount(any(), any()) } returns "uid-alice"

            repository.createAccount("alice@example.com", "Secret123!")

            verify(exactly = 1) { errorMonitor.setUserId("uid-alice") }
            verify(exactly = 0) { errorMonitor.setUserId("alice@example.com") }
        }

    @Test
    fun `when account creation fails, no user ID is set`() = runTest {
        coEvery {
            remoteDataSource.createAccount(any(), any())
        } throws IllegalStateException("boom")

        repository.createAccount("alice@example.com", "Secret123!")

        verify(exactly = 0) { errorMonitor.setUserId(any()) }
    }

    @Test
    fun `when the account is deleted, the user ID is cleared`() = runTest {
        coEvery { remoteDataSource.deleteCurrentAccount() } returns Unit

        repository.deleteCurrentAccount()

        verify(exactly = 1) { errorMonitor.setUserId(null) }
    }

    @Test
    fun `when account deletion fails, the user ID is kept`() = runTest {
        coEvery { remoteDataSource.deleteCurrentAccount() } throws IllegalStateException("boom")

        repository.deleteCurrentAccount()

        verify(exactly = 0) { errorMonitor.setUserId(any()) }
    }

    @Test
    fun `when logging out, the user ID is cleared before signOut`() = runTest {
        every { remoteDataSource.signOut() } returns Unit

        repository.logout()

        verifyOrder {
            errorMonitor.setUserId(null)
            remoteDataSource.signOut()
        }
    }

    @Test
    fun `when signOut is called alone, the user ID is cleared`() {
        every { remoteDataSource.signOut() } returns Unit

        repository.signOut()

        verify(exactly = 1) { errorMonitor.setUserId(null) }
    }

    /*
    FirebaseNetworkException's constructor calls android.text.TextUtils.isEmpty, which only exists
    as a stub in JVM unit tests ("Method ... not mocked"). TextUtils is stubbed just for the time of
    the construction, with its real behaviour, instead of turning on isReturnDefaultValues for every
    test (that would hide other accidental Android calls).
     */
    private fun firebaseNetworkException(): FirebaseNetworkException {
        mockkStatic(TextUtils::class)
        every { TextUtils.isEmpty(any()) } answers { firstArg<CharSequence?>().isNullOrEmpty() }
        return try {
            FirebaseNetworkException("offline")
        } finally {
            unmockkStatic(TextUtils::class)
        }
    }
}
