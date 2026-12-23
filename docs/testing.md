Moved from CLAUDE.md on 2026-12-23.

## UnconfinedTestDispatcher

- `MainDispatcherRule` (in the shared test source set) swaps
  `Dispatchers.Main` for a test dispatcher around every test —
  **`UnconfinedTestDispatcher`** specifically (not `StandardTestDispatcher`),
  chosen because ViewModel `init{}`-triggered coroutines need to complete
  before the very next line of the test reads `uiState.value`.

## Assertion philosophy

- Coverage target per ViewModel/use case: success path, a genuine
  not-found/empty case, and an exception → Error-state case, with
  assertions on the *specific* content of the state (exact message string),
  not just its type — a type-only assertion (`state is Error`) would pass
  even with the wrong error message and hide a real bug.
  This applies to text the user sees. Domain exceptions (e.g.
  `ChatException`) are asserted by **type** (plus meaningful properties
  such as `MessageTooLong.max`), not by their message text: that text is
  never shown (the ViewModel maps errors to its own strings), so asserting
  it only makes tests brittle. Exception: a test whose subject *is* the
  message (e.g. `ChatExceptionTest`).

## Turbine

**Turbine only where it's
needed**: for `StateFlow` UI state, plain `viewModel.uiState.value`
assertions after construction stay the default (most ViewModels trigger
their load in `init{}`, so construction alone is enough to assert
against). Turbine (`flow.test { awaitItem() / awaitError() }`) is used
when a test must observe a stream itself: one-shot events
(`AttendeeDetailViewModel.errorEvent`), or a cold `Flow` returned by a
use case that must forward items unchanged or fail with an error
(`ObserveMessagesUseCase`).
