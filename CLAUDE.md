# SocialClub — guide for Claude Code

## Project
Android portfolio app: attendees register for events (Firestore), look up their registrations by email,
and browse other attendees at the same event. Decisions should be documented and defensible.
- Background: `docs/architecture.md`, `docs/data-model.md`, `docs/decisions.md`, `docs/design-system.md`, `docs/testing.md`.
- Features: `specs/<feature>/`. Branches: `main` / `develop` (active work) / `feature/*`.

## Commands
```
./gradlew assembleDebug
./gradlew testDebugUnitTest            # JVM unit tests
./gradlew connectedDebugAndroidTest    # instrumented tests (emulator or device)
./gradlew spotlessApply                # format
./gradlew spotlessCheck
```
- Run `./gradlew --stop` after any `.editorconfig` change (the Gradle daemon keeps the old ktlint settings).

## Toolchain
min SDK 26, target SDK 34, compile SDK 37. AGP, Kotlin and KAPT versions: see `gradle/libs.versions.toml`.

## Architecture
- Single module `:app`. Packages: `core` (`Logger`, `runSuspendCatching`), `data`, `domain`, `ui` (the presentation layer: don't rename), `di`.
- Keep domain and data free of `android.*` where easy (possible KMP phase, see `docs/decisions.md`). Single module: flag modularization if it comes up, don't do it early.
- `ErrorMonitor` interface in `domain/monitoring`, Firebase implementation in `data/monitoring`.
- MVVM: the ViewModel exposes `StateFlow`; Compose collects it with `collectAsStateWithLifecycle`.
- Hilt, constructor injection everywhere. Only exceptions: `MainActivity` and `SocialClubApp` (Android constructs them).
- `hiltViewModel()` comes from `hilt-lifecycle-viewmodel-compose`, not `hilt-navigation-compose`.
- Repositories: interface + `Impl`, so tests can mock them. `@Singleton` wherever state is shared across ViewModels.
- Navigation: Nav2 with type-safe `@Serializable` routes; no string routes, no Nav3.
- Serialization: kotlinx.serialization for routes, GSON for RandomUser DTOs, Firestore `toObject()` for Firestore DTOs (default value on every field).
- Images: Coil through `AppAvatar`; `Gender.toPlaceholderDrawable()` while a photo loads.
- No local storage (Room was removed; adding it back is a new dependency).

## Data sources
- RandomUser.me (Retrofit + GSON, `PersonDto` → `Person`): demo list/detail, unrelated to events. Don't conflate the two.
- Firestore (`Attendee`, `Event`, `Registration`, `ContactRequest`, `Message`): the real app. Collections: `docs/data-model.md`.
- Firebase Auth: email/password sign-in.
- Icebreaker AI is a mock: `AiModule` binds `GenerateIcebreakerUseCase` to `MockGenerateIcebreakerUseCase`. No Anthropic API call.
- Security rules live in the Firebase console only: no `firestore.rules` in the repo (follow-up: `specs/chat/tasks.md`).

## Identity and session
- `currentAttendee` = the logged-in user; `guestAttendee` = any other attendee being viewed.
- Firebase Auth UID (`AuthRepository.currentUserUid()`) for everything security rules check: contact requests, messages, `pairIdOf`.
- `SessionManager` (`@Singleton`, no interface) holds `currentAttendee: StateFlow<Attendee?>`: the profile for display and queries.
  ViewModels inject it; don't pass the current user's ID through route arguments.
- ViewModels set session state; use cases only fetch and combine data.
- Exception: logout clears the session in `AuthRepositoryImpl.logout()` (mark deliberate → clear session → `signOut()` last),
  reused by the session-expired flow. See `specs/logout/plan.md`.

## ViewModel loading (why: `docs/architecture.md`)
- One-shot load: read the route argument from `SavedStateHandle`, load in `init{}`.
- Real-time Firestore listener: `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loading)`, not `init{}`.
- Exception, on purpose: `PersonDetailViewModel` takes a parameter + `LaunchedEffect(personId)` in the Screen.

## Logging and monitoring
- Inject `Logger` (`TimberLogger` in production, `FakeLogger` in tests). Never call `Timber` or `android.util.Log` in a class under test.
- Timber is used only inside `TimberLogger` (fixed tag `So_Social`).
- Debug vs release = which Trees `SocialClubApp.onCreate()` plants (`DebugTree` / `CrashlyticsTree`), never `BuildConfig.DEBUG` checks.
  `CrashlyticsTree` forwards only warnings and errors, through `ErrorMonitor`. See `specs/monitoring/`.

## UI conventions (design system: `docs/design-system.md`)
- `Spacing` (`xs`…`xxl`) instead of inline `.dp` literals in new code.
- Every screen: `SocialClubTheme(dynamicColor = false) { Surface(color = MaterialTheme.colorScheme.background) { ... } }`.
- `XyzScreen` (`hiltViewModel()`, collects state) delegates to `XyzContent` (plain parameters); previews and tests target `Content`.
- Every public Composable gets `@ThemePreviews` with realistic fake data (real names, `https://randomuser.me/...` photos).
- Accessibility: `semantics(mergeDescendants = true)`, `contentDescription = null` on decorative images, `onClickLabel` on interactive rows.

## Testing conventions (why: `docs/testing.md`)
- JUnit4 + MockK + `kotlinx-coroutines-test`. `MainDispatcherRule` uses `UnconfinedTestDispatcher`, not `StandardTestDispatcher`.
- Default: assert `viewModel.uiState.value` right after construction. Turbine only to observe a stream (one-shot events, a use case's `Flow`).
- `stateIn(WhileSubscribed)` state: collect it first (Turbine, or a `backgroundScope` collector as in `ChatViewModelTest.subscribe()`).
- MockK on interfaces, never concrete classes; hand-written fakes are fine for simple interfaces.
- Per ViewModel/use case: success, not-found/empty, exception → Error.
- Assert the exact text the user sees, not just the state type. Domain exceptions: assert the type (+ meaningful properties), not the message, unless the message itself is the test subject.
- Route-argument ViewModels: `SavedStateHandle(mapOf("key" to value))`.
- Test names: natural-language backticks, e.g. `` `when attendee is found, uiState becomes Success` ``.

## Spec-driven workflow
- Each feature: `specs/<feature>/spec.md` (what/why, AC1…, C1…), `plan.md` (how), `tasks.md` (test-first steps).
- Read `spec.md` and `plan.md` first. One task at a time, in `tasks.md` order.
- Never change a spec or plan decision silently: stop and ask; the spec changes first, then the code. Missing case → propose a new AC.
- Per task: 🔴 failing test → 🟢 minimum code → 🔵 refactor → run tests, tick the task, name the AC it satisfies.
- Never modify an existing test to make it pass: explain and ask. No code that no test requires.

## Rules for Claude Code
1. Minimal change: only the files the task needs. An extra idea becomes a note, not code.
   List the files first, then wait for my go.
2. Clean Architecture: domain has no android.* imports; ui depends on
   domain only (use cases or repository interfaces), never on data implementations or Firebase.
   Known exception: SessionManager and DeliberateLogoutFlag (data/session) are injected in ViewModels.
3. No new dependency or new pattern without asking me first, with a one-line reason.
   Versions go in libs.versions.toml.
4. Never run git commit or git push: I do it.
5. For code changes, before saying a step is done: ./gradlew spotlessApply, then
   ./gradlew testDebugUnitTest, then show me git diff --stat.
6. Before non-trivial logic, state the approach and trade-offs first, unless I say
   'just implement it'. If a request contradicts a decision in this file or a spec, say so first.
7. After a change, comment the why on non-trivial logic and name 1-2 edge cases
   or trade-offs.
