Moved from CLAUDE.md on 2026-12-23.

## SessionManager history

Injecting `SessionManager` directly into any ViewModel, rather than threading
the current user's ID through navigation route arguments, was a
deliberate simplification after first trying to share the current attendee via navigation
route arguments and via a shared-ViewModel-across-back-stack-entries
technique — both work, but were more ceremony than this app-wide need
justified.

## @Singleton cache bug

A real bug happened when `@Singleton` scope was missing on a
repository binding, causing a cache to silently not be shared between the
list and detail screens; found via targeted logging, not guesswork.

## Logger refactor

Injecting a `Logger` interface instead of calling a static logger
directly in a class under test was a deliberate refactor after
a static logger caused "Log not mocked" crashes in JVM unit tests.

## Nav2 vs Nav3

Using Jetpack Navigation Compose (Nav2) rather than Nav3 is a deliberate
choice given Nav3's bigger conceptual shift and this
project's timeline; awareness of Nav3 exists but no migration planned.

## KMP phase 2

A future phase may add an iOS version via Kotlin Multiplatform
(KMP), so when it's an easy choice, keep domain/data-layer code reasonably
platform-agnostic (avoid `android.*` imports outside the presentation/DI layers
when there's a straightforward alternative). Don't force this — just don't
paint into a corner for phase 2.
