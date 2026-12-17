[![CI](https://github.com/YosrHammami22/SocialClub/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/YosrHammami22/SocialClub/actions/workflows/ci.yml)

## Architecture
- Clean Architecture (data / domain / presentation layers)
- MVVM with unidirectional data flow via StateFlow
- Hilt for dependency injection
- Jetpack Compose with type-safe Navigation

## Tech
- Kotlin, Coroutines, Flow
- Jetpack Compose (Material 3), type-safe Navigation Compose
- Hilt for dependency injection
- Firebase: Firestore, Authentication (email/password), Crashlytics
- Retrofit (RandomUser.me API, demo screens)
- AI icebreaker: use case behind an interface, currently bound to a mock implementation
  (no LLM call yet; the real call will go through a backend to keep the API key out of the app)
- Tests: JUnit4, MockK, Turbine, kotlinx-coroutines-test, hand-written fakes
- Quality: Spotless + ktlint, GitHub Actions CI

## What I focused on
- Testable architecture — every ViewModel and repository depends on interfaces,
  swappable with fakes in unit tests
- Found and fixed a real singleton-scoping bug: a missing `@Singleton` on a
  repository binding caused an in-memory cache to silently not be shared across
  ViewModels
- Accessibility: merged semantics for screen readers, content descriptions on
  interactive elements, and preview variants for dark mode and large font scaling