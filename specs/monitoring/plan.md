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
| `ErrorMonitor` in `SocialClubApp` | **Field** injection (`@Inject lateinit var`). | Android builds the `Application` itself, so constructor injection is impossible (same exception as `MainActivity`). |

### Alternatives considered

| Option | Rejected because |
|---|---|
| Explicit `try/catch` blocks in the repository (`CancellationException` → `IOException` → `Exception`) | `runSuspendCatching` already rethrows cancellation, and `IOException` misses Firebase's network error (see Data). Reporting from the mapping's `else` branch gives the same result with no new code path. |
| Calling `FirebaseCrashlytics.getInstance()` directly where errors happen | Callers would depend on Firebase and couldn't be unit-tested with a mock. |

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
| AC8 | **Not implemented:** `ErrorMonitor.setUserId()` exists but has no caller |