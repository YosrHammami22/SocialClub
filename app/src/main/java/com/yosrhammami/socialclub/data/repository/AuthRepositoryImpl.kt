package com.yosrhammami.socialclub.data.repository

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.yosrhammami.socialclub.core.util.runSuspendCatching
import com.yosrhammami.socialclub.data.firestore.AuthRemoteDataSource
import com.yosrhammami.socialclub.data.session.DeliberateLogoutFlag
import com.yosrhammami.socialclub.data.session.SessionManager
import com.yosrhammami.socialclub.domain.model.AuthException
import com.yosrhammami.socialclub.domain.monitoring.ErrorMonitor
import com.yosrhammami.socialclub.domain.repository.AuthRepository
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val remoteDataSource: AuthRemoteDataSource,
    private val sessionManager: SessionManager,
    private val logoutFlag: DeliberateLogoutFlag,
    private val errorMonitor: ErrorMonitor
) : AuthRepository {

    override suspend fun createAccount(email: String, password: String): Result<String> {
        return runSuspendCatching {
            remoteDataSource.createAccount(email, password)
        }.recoverCatching { throw it.toAuthException() }
            // Firebase signs the new user in, so reports are linked to them from now on (monitoring AC8).
            .onSuccess { uid -> errorMonitor.setUserId(uid) }
    }

    override suspend fun signIn(email: String, password: String): Result<String> {
        return runSuspendCatching {
            remoteDataSource.signIn(email, password)
        }.recoverCatching { throw it.toSignInException() }
            // The Auth UID, never the email: reports must not carry personal data (monitoring AC8, C3).
            .onSuccess { uid -> errorMonitor.setUserId(uid) }
    }

    // Also cleared here, not only in logout(): SignInUseCase calls signOut() alone when it rejects
    // a mismatched account, and later reports must not stay linked to that account (monitoring AC8).
    override fun signOut() {
        errorMonitor.setUserId(null)
        remoteDataSource.signOut()
    }

    /*
    The order is the point (plan.md, locked by AuthRepositoryImplTest):
    1. mark deliberate first, so whoever reacts to the session ending knows not to show "session expired" (AC6);
    2. clear the session, so the previous user's data is gone from memory (AC5);
    3. sign out last, so there is never a moment where we're signed out but the user's data is still held.
    Lives here, not in a ViewModel: documented exception to "session state is set by ViewModels" (CLAUDE.md).
     */
    override suspend fun logout() {
        logoutFlag.markDeliberate()
        sessionManager.clear()
        // With step 2: the user's identity is dropped before signOut(), like the rest of their data.
        errorMonitor.setUserId(null)
        remoteDataSource.signOut()
    }

    override fun currentUserUid(): String? = remoteDataSource.currentUserUid()

    override suspend fun deleteCurrentAccount(): Result<Unit> {
        return runSuspendCatching {
            remoteDataSource.deleteCurrentAccount()
        }
            // Used as the rollback of a failed account creation: reports must not stay linked to an
            // account that no longer exists (monitoring AC8).
            .onSuccess { errorMonitor.setUserId(null) }
    }

    /*
    Only the `else` branch is reported to the ErrorMonitor: every named branch is an expected outcome
    (user input, network, rate limit) that the UI already handles, so reporting it would bury real bugs
    under noise. Cancellation never gets here: runSuspendCatching rethrows it before any mapping.
    Network is FirebaseNetworkException, not IOException: Firebase's network error doesn't extend IOException.
     */
    // WeakPassword is a subclass of InvalidCredentials in the Firebase SDK, so it must be checked first.
    private fun Throwable.toAuthException(): AuthException = when (this) {
        is FirebaseAuthWeakPasswordException -> AuthException.WeakPassword(this)
        is FirebaseAuthUserCollisionException -> AuthException.EmailAlreadyInUse(this)
        is FirebaseAuthInvalidCredentialsException -> AuthException.InvalidEmail(this)
        is FirebaseNetworkException -> AuthException.Network(this)
        else -> {
            errorMonitor.recordException(this)
            AuthException.Unknown(this)
        }
    }

    /*
    A separate mapping from account creation: the same Firebase type means something different here.
    On sign-in, FirebaseAuthInvalidCredentialsException is a wrong password, not a malformed email.
     */
    private fun Throwable.toSignInException(): AuthException = when (this) {
        is FirebaseAuthInvalidCredentialsException -> AuthException.InvalidCredentials(this)
        is FirebaseTooManyRequestsException -> AuthException.TooManyAttempts(this)
        is FirebaseNetworkException -> AuthException.Network(this)
        // Same rule as toAuthException: only the unexpected case is reported.
        else -> {
            errorMonitor.recordException(this)
            AuthException.SignInFailed(this)
        }
    }
}
