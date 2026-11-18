# Feature: Error monitoring

**Status:** Specify ✅ (retroactive) · Implement ⏳ (gaps marked below)
**Next:** `plan.md` (how) · `tasks.md` (test-first steps)

> This file describes **what** error monitoring must do and **why**.
> **Retroactive spec:** it documents what was already built (commits `822ffed`…`cfc7acb`), it does not
> plan new work. Each acceptance criterion says whether it is implemented and which test covers it.
> Technical choices are in [`plan.md`](./plan.md), tasks in [`tasks.md`](./tasks.md).

---

## User story

**As the** developer of SocialClub,
**I want** crashes and unexpected errors from real users to be reported to me,
**so that** I can find and fix bugs I never see on my own device.

---

## Constraints

- **C1 — Opt-in.** Nothing is collected until the app turns collection on.
- **C2 — No noise.** Only unexpected errors are reported. Errors the app already handles (no network, a mistake by the user, the user leaving a screen) are not bugs and are never reported.
- **C3 — No personal data.** A report can be linked to the user's anonymous account identifier, never to their email address.

---

## Acceptance criteria

> Legend: ✅ implemented and tested · ⚠️ implemented, no test · ❌ not implemented.
> All tests are in `app/src/test/java/com/yosrhammami/socialclub/`.

### AC1 — An unexpected error during account creation is reported ✅
- **Given** I am creating my account
- **When** it fails for a reason the app doesn't expect
- **Then** the error is reported
- **And** I see the generic "couldn't create your account" message

Test: `data/repository/AuthRepositoryImplTest.kt` — `when account creation fails unexpectedly, the error is reported and Unknown is returned`

### AC2 — An unexpected error during sign-in is reported ✅
- **Given** I am signing in
- **When** it fails for a reason the app doesn't expect
- **Then** the error is reported
- **And** I see the generic "couldn't sign you in" message

Test: `data/repository/AuthRepositoryImplTest.kt` — `when sign-in fails unexpectedly, the error is reported and SignInFailed is returned`

### AC3 — A network error is not reported ✅
- **Given** my device has no network connection
- **When** account creation or sign-in fails because of it
- **Then** nothing is reported
- **And** I see the network error message

Tests: `data/repository/AuthRepositoryImplTest.kt`
- `when account creation fails on the network, nothing is reported and Network is returned`
- `when sign-in fails on the network, nothing is reported and Network is returned`

### AC4 — A mistake by the user is not reported ⚠️
- **Given** I am creating my account or signing in
- **When** it fails because of my input (weak password, email already used, invalid email, wrong password) or because of too many attempts
- **Then** nothing is reported
- **And** I see the message for that specific case

Implemented by the error mapping in `AuthRepositoryImpl` (only its last, "anything else" branch reports).
**No test** checks that these cases are *not* reported.

### AC5 — Leaving a screen during a request is not reported ⚠️
- **Given** account creation or sign-in is in progress
- **When** I leave the screen and the request is cancelled
- **Then** nothing is reported, and no error is shown

Implemented: the cancellation is rethrown before the error mapping runs.
Test of the mechanism only: `core/util/RunSuspendCatchingTest.kt` — `when block is cancelled, rethrows CancellationException instead of returning failure`.
**No test** in `AuthRepositoryImplTest` checks that a cancellation reaches no report.

### AC6 — Collection is off by default, on only in release builds ⚠️
- **Given** the app has just been installed
- **When** it starts for the first time
- **Then** nothing is collected before the app decides (C1)
- **When** the app runs a debug build
- **Then** nothing is collected
- **When** the app runs a release build
- **Then** crashes and reported errors are collected

Implemented in the Manifest (collection off) and in `SocialClubApp.onCreate()`. **No test.**

### AC7 — Every report says which build it comes from ⚠️
- **Given** collection is on
- **When** a crash or an error is reported
- **Then** the report carries the build type (e.g. `release`)

Implemented in `SocialClubApp.onCreate()`. **No test.**

### AC8 — Reports are linked to the user's account identifier, never their email ⚠️
- **Given** I am signed in
- **When** a crash or an error is reported
- **Then** the report carries my account identifier (C3), and never my email address
- **When** I log out
- **Then** later reports are no longer linked to me

Implemented in `AuthRepositoryImpl` (sign-in, account creation, logout, sign-out, account deletion) and
in `SocialClubApp.onCreate()` (app start with an existing session).
Tests: `data/repository/AuthRepositoryImplTest.kt` — the 8 `user ID` tests.
**No test** for the call at app start.

### AC9 — In release, logged warnings and errors travel with the next report ⚠️
- **Given** the app runs a release build
- **When** it logs a warning or an error
- **Then** that message is kept as a breadcrumb and attached to the next crash or error report

Implemented: `CrashlyticsTree`, planted in release in `SocialClubApp.onCreate()`.
Test: `core/util/CrashlyticsTreeTest.kt` — `a WARN log is sent once to the error monitor as a breadcrumb`.
**No test** for the release-only planting.

### AC10 — Logging an error never creates a report by itself ✅
- **Given** the app runs a release build
- **When** it logs an error, even with an exception attached
- **Then** no report is created by that log: only an error reported directly creates one

Test: `core/util/CrashlyticsTreeTest.kt` — `an ERROR log with a throwable never records an exception`

### AC11 — In release, debug and info logs are not sent ⚠️
- **Given** the app runs a release build
- **When** it logs a debug or info message
- **Then** that message is not sent anywhere, not even as a breadcrumb

Implemented: `CrashlyticsTree` drops everything below WARN; `DebugTree` is planted in debug only.
Test: `core/util/CrashlyticsTreeTest.kt` — `a DEBUG log is not sent to the error monitor`.
**No test** for INFO on its own (same filter as DEBUG), nor for the debug-only planting.

### AC12 — A breadcrumb never carries the exception's details ✅
- **Given** the app runs a release build
- **When** it logs an error with an exception attached
- **Then** the breadcrumb holds only the logged message, never the exception's text or stack trace (C3)

Test: `core/util/CrashlyticsTreeTest.kt` — `an ERROR log with a throwable sends only the message, without the stack trace`

> AC12 was added while implementing Q4: Timber appends the stack trace to the logged message.

---

## Implementation

How this spec is built (layers, classes, alternatives rejected): see [`plan.md`](./plan.md).
Test-first steps and open work: see [`tasks.md`](./tasks.md).

---

## Decisions

| Question | Decision | Reason |
|---|---|---|
| Which errors are reported? | Only the ones the app doesn't expect (the "anything else" case of each error mapping). | Expected errors are already handled by the UI; reporting them would bury real bugs under noise (C2). |
| Report network errors? | **No.** | A lost connection is a normal situation on a phone, not a bug (AC3). |
| Report cancellations? | **No.** | Leaving a screen is a user action, not a failure (AC5). |
| Collect in debug builds? | **No.** | Development crashes would pollute the production dashboard (AC6). |
| Collect before the app decides? | **No**, collection is off in the Manifest. | Opt-in by default (C1); the user-consent step can then replace the build check (Q3). |
| Identify the user how? | Account identifier only, never the email. | An email is personal data; the identifier is enough to group reports by user (C3). |
| Send logs to monitoring? | **Yes, in release:** warnings and errors as breadcrumbs only (AC9); debug and info are dropped (AC11). | Breadcrumbs show what led to a report. Debug and info are too frequent to be useful there. |
| Can a log create a report? | **No.** Reports are created only by reporting an error directly (AC10). | One entry point: an error both reported and logged would otherwise appear twice in the dashboard (C2). |

---

## Open questions

### Q1 — Should `deleteCurrentAccount()` report its failures?
It has no error mapping, so it has no "anything else" branch and reports nothing today.
An unexpected failure while deleting an account is invisible.

**Not decided.**

### Q2 — Noise from known but unmapped Firebase errors
The "anything else" branch also receives Firebase errors that are known but not mapped (e.g. a disabled
account). They will be reported as bugs. If they show up in the dashboard, each one needs its own case
in the mapping (and probably its own message for the user).

**Not decided.**

### Q3 — User consent (GDPR)
Collection is currently turned on by build type only. A `TODO` in `SocialClubApp` says it must be replaced
by the user's consent. Collection stays on between launches once set, so refusing consent must turn it
off explicitly, not just skip the call.

**Not decided.**

### Q4 — Reporting through the logger (Timber + a Crashlytics tree)
The logging setup plants no tree in release builds. A Crashlytics tree for release was planned, so that
logged errors also reach monitoring. **Not done yet.**

**Decided:** in release only, a Crashlytics tree sends warning and error logs as breadcrumbs through
`ErrorMonitor.log(message)` (AC9). It **never** calls `recordException`: `ErrorMonitor` stays the single
entry point for reports, and they are created only where an error is reported directly (AC10). Debug and
info logs are ignored (AC11). A breadcrumb holds the logged message only, never the stack trace (AC12).

---

## Out of scope

- Performance Monitoring.
- Analytics.