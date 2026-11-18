# Plan: Error monitoring

**Status:** Plan ✅ (retroactive: written after the implementation, commits `822ffed`…`cfc7acb`)
**Spec:** [`spec.md`](./spec.md) · **Tasks:** [`tasks.md`](./tasks.md)

> This file describes **how** the spec is built in SocialClub's architecture.
> Every decision points back to an acceptance criterion (AC) or constraint (C) in `spec.md`.

---

## Overview

```
SocialClubApp.onCreate() ──setCollectionEnabled / setCustomKey──┐   (AC6, AC7)
                                                                │
AuthRepositoryImpl ──recordException (else branch only)─────────┤   (AC1–AC5)
                                                                ▼
                                                   ErrorMonitor (interface, domain)
                                                                │  MonitoringModule (@Binds)
                                                                ▼
                                                   FirebaseErrorMonitor (data)
                                                                │
                                                                ▼
                                                   FirebaseCrashlytics
```

---

## Domain

| Element | Decision | Why |
|---|---|---|
| `domain/monitoring/ErrorMonitor` | Interface: `recordException`, `setUserId`, `setCustomKey`, `log`, `setCollectionEnabled`. No Firebase import. | Callers stay testable with a mock, and the domain stays platform-agnostic (KMP). |

---

## Data

| Element | Decision | Why |
|---|---|---|
| `data/monitoring/FirebaseErrorMonitor` | The only class that knows Crashlytics. `FirebaseCrashlytics` is injected. | A test can pass a mock and verify the delegation. |
| `setUserId(null)` | Sends `""`. | Crashlytics has no "clear user" call; an empty string is its way to unset the user (AC8, logout case). |
| `AuthRepositoryImpl` | `recordException()` only in the `else` branch of `toAuthException()` and `toSignInException()`. | AC1, AC2. Every named branch is an expected outcome the UI already handles (C2, AC3, AC4). |
| Network errors | Recognised as `FirebaseNetworkException`, not `IOException`. | Firebase's network error doesn't extend `IOException`; catching `IOException` would report real network failures as bugs (AC3). |
| Cancellation | Handled by `runSuspendCatching`, which rethrows it before the mapping runs. | AC5. No extra code in the repository. |
| User ID on sign-in | `AuthRepositoryImpl.signIn()` and `AuthRepositoryImpl.createAccount()` call `setUserId(uid)` on success, with the Firebase Auth UID returned by the data source. Never the email. | AC8, C3. The repository is the only place that receives the UID right when the session opens. Account creation counts: Firebase also signs the new user in. |
| User ID on account deletion | `AuthRepositoryImpl.deleteCurrentAccount()` calls `setUserId(null)` on success only. | AC8. Used as the rollback of a failed account creation: reports must not stay linked to a deleted account. If the deletion fails, the account still exists, so the UID is kept. **Trade-off:** if `linkAuthUid` fails, the UID is set then cleared a moment later. |
| User ID on sign-out | `setUserId(null)` in `AuthRepositoryImpl.logout()` (with the session clear, **before** `signOut()`) and in `AuthRepositoryImpl.signOut()`. | AC8. `signOut()` is also called alone when `SignInUseCase` rejects a mismatched account; without it, later reports would stay linked to that refused account. |

---

## DI

| Element | Decision | Why |
|---|---|---|
| `di/MonitoringModule` | `@Binds @Singleton` `FirebaseErrorMonitor` → `ErrorMonitor`. | Interface binding (project convention). One shared instance, so keys and user ID set once apply to every later report. |
| `FirebaseCrashlytics` | `@Provides @Singleton` `FirebaseCrashlytics.getInstance()`. | Third-party class with no `@Inject` constructor. |

---

## App startup

| Element | Decision | Why |
|---|---|---|
| Manifest | `firebase_crashlytics_collection_enabled = false`. | Collection off until the app turns it on (C1, AC6). |
| `SocialClubApp.onCreate()` | `setCollectionEnabled(!BuildConfig.DEBUG)`. | AC6. Temporary: a `TODO` says it must become the user's consent (spec Q3). |
| `SocialClubApp.onCreate()` | `setCustomKey("build_type", BuildConfig.BUILD_TYPE)`. | AC7. |
| `SocialClubApp.onCreate()` | `authRepository.currentUserUid()?.let { errorMonitor.setUserId(it) }`. | AC8. A user still signed in from a previous launch goes through no sign-in. The Crashlytics docs don't say whether the user ID is kept between launches, so it is set again on every start. Nothing is sent when nobody is signed in. |
| `ErrorMonitor`, `AuthRepository` in `SocialClubApp` | **Field** injection (`@Inject lateinit var`). | Android builds the `Application` itself, so constructor injection is impossible (same exception as `MainActivity`). |

### Alternatives considered

| Option | Rejected because |
|---|---|
| Explicit `try/catch` blocks in the repository (`CancellationException` → `IOException` → `Exception`) | `runSuspendCatching` already rethrows cancellation, and `IOException` misses Firebase's network error (see Data). Reporting from the mapping's `else` branch gives the same result with no new code path. |
| Calling `FirebaseCrashlytics.getInstance()` directly where errors happen | Callers would depend on Firebase and couldn't be unit-tested with a mock. |
| One Firebase auth state listener in the data layer calling `setUserId` on every change (AC8) | Would replace the calls spread over `signIn`, `createAccount`, `signOut`, `logout`, `deleteCurrentAccount` and `onCreate()` with a single place, but is a bigger change and a new mechanism to test. Kept as a possible refactor. |

---

## Logs as breadcrumbs (Q4)

| Element | Decision | Why |
|---|---|---|
| `core/util/CrashlyticsTree` | A `Timber.Tree`, next to `TimberLogger`, taking `ErrorMonitor` in its constructor. | `ErrorMonitor` keeps Crashlytics out of the tree, so a JVM test can pass a mock (`CrashlyticsTreeTest`). Timber is extended here, not called: app code still logs through `Logger`. |
| Priority filter | `priority < Log.WARN` → ignored; WARN and ERROR → `errorMonitor.log(message)`. | AC9, AC11. |
| `recordException` | **Never** called by the tree, even with a throwable. | AC10: reports are created only where an error is reported directly; a logged error would otherwise be reported twice. |
| Planting | In release only, in `SocialClubApp.onCreate()` (T15). | AC9, AC11. `DebugTree` stays debug only. |

### What the breadcrumb contains (AC12)

Timber hands the tree a `message` that **already includes the throwable's stack trace** when one is logged
(`logger.e("…", e)`). **Decided:** the message only. The tree cuts `message` at `t.toString()` (the first
line of the stack trace) and trims the end.

| Option | Rejected because |
|---|---|
| Send Timber's `message` as is | The exception's text could hold personal data (C3) and the stack trace fills Crashlytics' log buffer. |
| Cut at `"\n" + t.toString()` | With an empty message, Timber sends the stack trace alone, with no leading newline: it would be sent whole. |

**Trade-off:** a message that itself contains the exception (`logger.e("Failed: $e", e)`) is cut at that
point. No log in the app does this today.

---

## Coverage

| AC | Covered by |
|---|---|
| AC1 | `else` branch of `toAuthException()` → `recordException()` |
| AC2 | `else` branch of `toSignInException()` → `recordException()` |
| AC3 | `FirebaseNetworkException` → `AuthException.Network`, no report |
| AC4 | Named branches of both mappings, no report |
| AC5 | `runSuspendCatching` rethrows cancellation before the mapping |
| AC6 | Manifest flag + `setCollectionEnabled(!BuildConfig.DEBUG)` |
| AC7 | `setCustomKey("build_type", BuildConfig.BUILD_TYPE)` |
| AC8 | `setUserId(uid)` on sign-in and account creation success, and at app start for an existing session; `setUserId(null)` in `logout()`, `signOut()` and on `deleteCurrentAccount()` success |
| AC9 | `CrashlyticsTree`: WARN / ERROR → `errorMonitor.log(message)`, planted in release |
| AC10 | `CrashlyticsTree` never calls `recordException` |
| AC11 | `CrashlyticsTree` ignores priorities below WARN; `DebugTree` planted in debug only |
| AC12 | `CrashlyticsTree` sends `message` cut before `t.toString()` |