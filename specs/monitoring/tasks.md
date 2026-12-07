# Tasks: Error monitoring

**Status:** Tasks ✅ (retroactive) · Implement ⏳ (open tasks below)
**Spec:** [`spec.md`](./spec.md) · **Plan:** [`plan.md`](./plan.md)

> **Retroactive list.** Monitoring was built **before** this spec (commits `822ffed`…`cfc7acb`), so the
> checked tasks below record what exists and which test covers it. They were **not** necessarily done
> test-first. Every unchecked task follows the normal loop below.

## How to work through this list

For **each** open task, in order:

1. 🔴 **Red** — run the task's test. It fails (often it doesn't even compile yet).
2. 🟢 **Green** — write the **minimum** code to make it pass. **Never edit the test to make it pass.**
3. 🔵 **Refactor** — clean up, tests stay green.
4. ✅ **Prove it** — temporarily break the code and check the test turns red. Then restore.
5. Tick the box below.

---

## Done — unit tests (`app/src/test/...`)

- [x] **T1 · Data · AC1**
  `AuthRepositoryImpl.createAccount()`: an unexpected failure is reported once with the original exception, and
  `AuthException.Unknown` is returned.
  Test: `data/repository/AuthRepositoryImplTest.kt` — `when account creation fails unexpectedly, …`

- [x] **T2 · Data · AC2**
  `AuthRepositoryImpl.signIn()`: an unexpected failure is reported once with the original exception, and
  `AuthException.SignInFailed` is returned.
  Test: `data/repository/AuthRepositoryImplTest.kt` — `when sign-in fails unexpectedly, …`

- [x] **T3 · Data · AC3**
  `createAccount()` and `signIn()`: `FirebaseNetworkException` → `AuthException.Network`, nothing reported.
  Test: `data/repository/AuthRepositoryImplTest.kt` — `when account creation fails on the network, …`,
  `when sign-in fails on the network, …` (`TextUtils` stubbed only while building the Firebase exception)

## Done — code without a unit test

- [x] **T4 · Domain · all ACs**
  `ErrorMonitor` interface, no Firebase import.

- [x] **T5 · Data · all ACs**
  `FirebaseErrorMonitor` (delegates to an injected `FirebaseCrashlytics`; `setUserId(null)` → `""`).

- [x] **T6 · DI · all ACs**
  `MonitoringModule`: `@Binds @Singleton` `ErrorMonitor`, `@Provides @Singleton` `FirebaseCrashlytics`.

- [x] **T7 · App · AC6, AC7**
  Manifest flag `firebase_crashlytics_collection_enabled = false`; `SocialClubApp.onCreate()` calls
  `setCollectionEnabled(!BuildConfig.DEBUG)` and `setCustomKey("build_type", BuildConfig.BUILD_TYPE)`.

---

## Open — missing tests

- [ ] **T8 · Data · AC4**
  `AuthRepositoryImplTest`: each expected user error (weak password, email already used, invalid email,
  invalid credentials, too many attempts) maps to its `AuthException` and reports nothing.

- [ ] **T9 · Data · AC5**
  `AuthRepositoryImplTest`: when `createAccount()` / `signIn()` is cancelled, the `CancellationException` is
  rethrown and nothing is reported.

- [ ] **T10 · App · AC6**
  Collection is off in debug and on in release.
  **How to test is open:** the logic sits in `SocialClubApp.onCreate()`, which a plain JVM test can't run
  (no Robolectric in the project). Options: extract it into a small injectable class taking the debug flag,
  or add Robolectric. Decide before writing the test.

- [ ] **T11 · App · AC7**
  The `build_type` custom key is set at startup. Same open point as T10 (both live in `onCreate()`).

## Done — AC8

- [x] **T12 · Data · AC8**
  `AuthRepositoryImpl`: `setUserId(uid)` on `signIn()` / `createAccount()` success (never the email), nothing on
  failure; `setUserId(null)` in `logout()` (before `signOut()`), in `signOut()`, and on `deleteCurrentAccount()`
  success only.
  Test: `data/repository/AuthRepositoryImplTest.kt` — the 8 `user ID` tests (`when sign-in succeeds, …`,
  `when account creation succeeds, …`, `when logging out, the user ID is cleared before signOut`, …)

- [x] **T13 · App · AC8**
  `SocialClubApp.onCreate()`: `setUserId(uid)` when a user is already signed in at app start.
  **No test:** same open point as T10 (logic in `onCreate()`).

## Done — logs as breadcrumbs (Q4)

- [x] **T14 · Core · AC9, AC10, AC11, AC12**
  `CrashlyticsTree(errorMonitor)`: WARN and ERROR → `errorMonitor.log(…)` with the message only, no stack trace;
  below WARN → nothing; **never** `recordException`, even when an exception is attached.
  Test: `core/util/CrashlyticsTreeTest.kt` (mocked `ErrorMonitor`, 4 tests). INFO and VERBOSE have no dedicated
  test: same `< WARN` filter as the DEBUG test.

- [x] **T15 · App · AC9, AC11**
  `SocialClubApp.onCreate()` plants the tree in release only (`DebugTree` stays debug only).
  **No test:** same open point as T10 (logic in `onCreate()`).