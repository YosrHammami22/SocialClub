Moved from CLAUDE.md on 2026-12-23.

## init{} vs LaunchedEffect vs WhileSubscribed

- Most ViewModels read their route argument via `SavedStateHandle` +
  trigger loading in `init{}` (not `LaunchedEffect` in the Composable) —
  this is deliberate: `init{}` runs exactly once per ViewModel instance, so
  it's inherently rotation-safe with no extra guard needed. One
  ViewModel, `PersonDetailViewModel`, still uses the more
  "explicit/traceable" pattern (a parameter + `LaunchedEffect(personId)` in
  the Screen; there's no manual already-loaded guard) where that
  was chosen deliberately for traceability — both patterns are intentional,
  not inconsistency.
- **One-shot loads vs real-time listeners.** A one-shot load (fetch once,
  show the result) uses `init{}` as above. A real-time Firestore listener
  (e.g. `ChatViewModel.uiState`) is exposed with
  `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loading)`
  instead: the listener only runs while the screen collects it, closes 5 s
  after the screen stops observing (app in background → no reads wasted),
  and survives a rotation without re-subscribing. `init{}` would keep the
  listener open until the ViewModel is cleared. Both patterns are
  intentional.
