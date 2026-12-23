# SocialClub — Project Memory for Claude

## What this project is
A personal Android portfolio app (event/people-matching: attendees register for
events via a Firestore-backed system, look up their registrations by email, and
browse/view other attendees at the same event). The goal is deliberate,
well-reasoned engineering: decisions should be documented and defensible, not
just functional.

GitHub: https://github.com/YosrHammami22/SocialClub (`develop` branch is active
work; `main`/`develop`/`feature/*` branching).

## Two coexisting data sources — don't conflate them
1. **RandomUser.me REST API** (`PeopleListScreen`/`PersonDetailScreen`) — a
   separate demo feature (list/detail of random fake people), unrelated to the
   event/attendee system. Retrofit + GSON, its own DTOs/mapper (`PersonDto` →
   `Person`).
2. **Firestore** (`Attendee`, `Event`, `Registration`, `ContactRequest`,
   `Message`) — the real app logic.
   **Security rules live in the Firebase console only** — there is no
   `firestore.rules` in the repo yet, so they aren't versioned, reviewed or
   tested (follow-up, `specs/chat/tasks.md`).

Naming convention, used consistently: **`currentAttendee`** = the logged-in
user (enters their email on Home, then creates a password or signs in with
Firebase Auth; the profile is put into `SessionManager` once the attendee
screen has loaded it); **`guestAttendee`** = any other
attendee being viewed (event's guest list, or their detail screen).

## Architecture
- Single Gradle module: `:app` (will likely need modularization before a KMP
  phase — flag this if it comes up naturally, don't do it preemptively).
- Clean Architecture: `data` / `domain` / `presentation` (package name is
  `ui`, historically, not `presentation` — don't rename without a reason).
  Shared utilities (`Logger`, `runSuspendCatching`) live in `core/util`;
  error reporting is split into `domain/monitoring` (the `ErrorMonitor`
  interface) and `data/monitoring` (the Firebase implementation).
- MVVM, unidirectional data flow: ViewModel exposes `StateFlow`, Compose
  collects with `collectAsStateWithLifecycle`.
- DI: Hilt, constructor injection everywhere (never field injection, except
  `MainActivity` and `SocialClubApp`, which Android itself constructs).
  `hiltViewModel()` comes from `hilt-lifecycle-viewmodel-compose`, not
  `hilt-navigation-compose`. Repositories are built
  around interfaces (e.g. `AttendeeRepository` + `AttendeeRepositoryImpl`,
  `EventRepository`, `RegistrationRepository`) specifically so they can be
  swapped for mocks in tests. `@Singleton` scope matters wherever state must
  be shared across ViewModels.
- **`SessionManager`** (`@Singleton`, no interface needed) holds
  `currentAttendee: StateFlow<Attendee?>` — the one piece of genuinely
  app-wide state the app manages itself (the signed-in identity is owned by
  Firebase Auth, see below). Any ViewModel injects it directly rather than threading
  the current user's ID through navigation route arguments.
- **Current user identity: two sources, two jobs.** Anything checked by
  Firestore security rules (contact requests, messages, `pairIdOf`) uses the
  **Firebase Auth UID**, read through `AuthRepository.currentUserUid()` —
  rules only know `request.auth.uid`, never an attendee document ID.
  `SessionManager` stays the source of the current **`Attendee` profile**
  (name, photo, email, attendee ID) for display and attendee/event queries.
- Setting session state is a ViewModel responsibility, not a use case's —
  use cases stay narrowly about fetching/combining data; "this fetch means
  the user is now logged in" is a presentation-layer interpretation of that
  data, not an inherent property of fetching it.
  **Exception: logout.** Clearing the session happens inside
  `AuthRepositoryImpl.logout()`, not in a ViewModel. Reason: logout is several
  steps in a strict order (mark deliberate → clear session → `signOut()` last),
  the ViewModel must not touch Firebase, and the session-expired flow
  (`AuthObserverViewModel` + `AuthNavigationDecider`, with
  `DeliberateLogoutFlag` telling a deliberate logout apart from an expired
  session) must reuse the exact same steps. See `specs/logout/plan.md`.
- Navigation: **Jetpack Navigation Compose (Nav2)**, not Nav3 — type-safe
  routes via `@Serializable` objects/data classes (Nav2 2.8+), not string
  routes.
- Networking: Retrofit + GSON for RandomUser. The Icebreaker AI feature is
  currently a mock: `AiModule` binds `GenerateIcebreakerUseCase` to
  `MockGenerateIcebreakerUseCase` (fixed text after a 1 s delay). No
  Anthropic API call, and no second Retrofit instance exists yet.
- Backend: Firebase — Firestore for data, Firebase Auth for sign-in with
  email/password.
- Local storage: none. Room was planned for a "favorites" feature that was
  cut for scope, and it has been removed completely (no dependency, no
  entities or DAOs). Adding it back means adding a new dependency.
- Images: Coil (`AsyncImage`), with `AppAvatar` as the standard wrapper
  (photo if present, else a colored initial-letter fallback). While a photo
  is loading, a gendered illustration is still shown:
  `Gender.toPlaceholderDrawable()` in `ui/util/GenderPlaceholder.kt`, used by
  `AttendeeScreen`, `PersonListItem` and `PersonDetailScreen`.
- Serialization: kotlinx.serialization for Nav routes; GSON for
  Retrofit/RandomUser DTOs; Firestore's own `toObject()`/`toObjects()` for
  Firestore DTOs (which require a no-arg constructor, hence default values
  on every Firestore DTO field).
- Logging: an injected `Logger` interface (`TimberLogger` in production,
  `FakeLogger` in tests) — never a static logger (`Timber`, `android.util.Log`)
  called directly in a class under test.
  **Timber sits behind the interface**, used only inside `TimberLogger`
  (fixed tag `So_Social`, else every log would be tagged `TimberLogger`).
  The debug/release switch is **which Trees are planted** in
  `SocialClubApp.onCreate()` (`DebugTree` in debug; `CrashlyticsTree` in
  release, which forwards only warnings and errors to Crashlytics through
  `ErrorMonitor` as breadcrumbs) — not `BuildConfig.DEBUG` checks in the
  logger. See `specs/monitoring/`.
- min SDK 26, target SDK 34, compile SDK 37. Toolchain (AGP, Kotlin, which
  is built into AGP, KAPT through `com.android.legacy-kapt`): see
  `gradle/libs.versions.toml`.

## Design system (`ui/theme/`, `ui/components/`)
- Spacing: a `Spacing` object (`xs`/`sm`/`md`/`lg`/`xl`/`xxl`, `4.dp` to
  `48.dp`) — always used instead of inline `.dp` literals in new code.
- Every screen wraps content in `SocialClubTheme(dynamicColor = false) {
  Surface(color = MaterialTheme.colorScheme.background) { ... } }` — a
  `Surface` is required to actually paint the background color; without
  it, `MaterialTheme` only makes colors *available*, it doesn't render one.

## Compose conventions
- Every public Composable gets preview coverage using the shared
  `@ThemePreviews` multi-preview annotation (light, dark, large font 200%,
  dark + large font) — don't hand-write four separate `@Preview` blocks.
- Feed realistic fake data in previews (real-looking names, a real
  `https://randomuser.me/...` photo URL where relevant) — never empty
  strings or placeholder text.
- Merged semantics (`Modifier.semantics(mergeDescendants = true)`) +
  `contentDescription = null` on purely decorative images +
  `onClickLabel` for meaningful action announcements on interactive rows —
  this app is meant to demonstrate real accessibility awareness, not just
  pass a glance.
- Stateful/stateless split on every screen: a `XyzScreen` (takes
  `hiltViewModel()`, collects state) delegates to a `XyzContent` (takes
  plain parameters, no Hilt) — previews and future tests target the
  `Content` function, never the `Screen` function directly, since Hilt
  can't resolve inside `@Preview`.

## Testing conventions
- JUnit4 + MockK + `kotlinx-coroutines-test`.
- **Exception to "read `.value` after construction":** a `StateFlow` built
  with `stateIn(..., WhileSubscribed(...), ...)` only runs its upstream while
  something collects it. Reading `uiState.value` right after construction
  stays `Loading` forever. Tests must collect it: Turbine
  (`uiState.test { ... }`) or a `backgroundScope` collector on
  `UnconfinedTestDispatcher(testScheduler)` that plays the Composable's role
  (see `ChatViewModelTest.subscribe()`), then read `.value`.
- Mock interfaces/use-case classes with MockK (`mockk<SomeRepository>()`,
  `coEvery { mock.fn(any()) } returns ...` / `throws ...`), never concrete
  classes. A hand-written fake (e.g. `FakePersonRepository`,
  `FakeLogger`) is also a legitimate, used pattern for simpler interfaces —
  both styles appear in this codebase deliberately, not inconsistently.
- Test naming: natural-language backtick names describing the scenario and
  expected outcome, e.g.
  `` `when attendee is found, uiState becomes Success` ``  — not a rigid
  given/when/then template.
- `SavedStateHandle(mapOf("key" to value))` is how route-argument-driven
  ViewModels are constructed in tests — no real Navigation/Hilt needed.

## How I want you to work with me
1. Before writing non-trivial logic, briefly state the approach and
   trade-offs (or ask what I'd try first) rather than defaulting straight
   to a full solution — unless I explicitly say "just implement it."
2. After writing non-trivial logic, add a short comment explaining *why*,
   not just *what*.
3. After a meaningful change, call out 1-2 edge cases or trade-offs worth
   discussing in review.
4. Don't introduce a new library or pattern without a one-line reason it's
   the right tool here — every dependency should be justifiable.
5. If something I ask for contradicts an existing, deliberate decision
   documented above, say so explicitly before proceeding — don't silently
   go along with a change that reverts a choice I made for a reason.

## Spec-driven workflow (added for new features)
New features are built spec-first. Each feature lives in `specs/<feature>/`:

| File | Contains |
|---|---|
| `spec.md` | **What** and **why**: user story, acceptance criteria (AC1…), constraints (C1…), decisions with reasons, out of scope. No technology. |
| `plan.md` | **How**: layers, classes, order of operations, alternatives rejected. Each decision points to an AC. |
| `tasks.md` | Small test-first steps, each linked to an AC, with a checkbox. |

1. Before writing code for a feature, read its `spec.md` and `plan.md`.
2. Work on **one task at a time**, in the order of `tasks.md`.
3. Never change a spec or plan decision silently. If the code needs something
   the spec doesn't say, or contradicts it, stop and ask: the spec is updated
   first, then the code. If a missing case is found, propose a new AC.
4. If a spec/plan decision contradicts a convention documented in this file,
   say so before implementing (same rule as point 5 above).

## Test-first loop (per task)
1. 🔴 Run the task's test and show that it fails.
2. 🟢 Write the **minimum** code to make it pass.
3. 🔵 Refactor with tests green.
4. Run the tests, show the result, tick the task in `tasks.md`.

- **Never modify an existing test to make it pass.** If a test looks wrong,
  explain why and ask.
- Don't write code that no test requires.
- After each task, name the acceptance criterion it satisfies.
