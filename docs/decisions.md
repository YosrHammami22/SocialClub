Moved from CLAUDE.md on 2026-12-23.

## SessionManager history

This was a
deliberate simplification after first trying to share it via navigation
route arguments and via a shared-ViewModel-across-back-stack-entries
technique — both work, but were more ceremony than this app-wide need
justified.

## @Singleton cache bug

a real bug happened when it was missing on a
repository binding, causing a cache to silently not be shared between the
list and detail screens; found via targeted logging, not guesswork.

## Logger refactor

this was a deliberate refactor after
a static logger caused "Log not mocked" crashes in JVM unit tests.

## Nav2 vs Nav3

Deliberate choice given Nav3's bigger conceptual shift and this
project's timeline; awareness of Nav3 exists but no migration planned.

## KMP phase 2

A future phase may add an iOS version via Kotlin Multiplatform
(KMP), so when it's an easy choice, keep domain/data-layer code reasonably
platform-agnostic (avoid `android.*` imports outside the presentation/DI layers
when there's a straightforward alternative). Don't force this — just don't
paint into a corner for phase 2.
