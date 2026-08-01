# 01 — Build the shared search-error-handling mechanism

**What to build:** A reusable function that wraps any search-derived `Flow`, so that when the underlying query throws, the app doesn't crash. On failure it: calls `CrashLogger.logError(throwable, source)` with a caller-supplied source label, posts a generic `ShowSnackbarMessageEvent` via `GlobalBus.post(...)` (same fixed message text regardless of the exception, no raw exception detail exposed), and emits an empty fallback value instead of propagating the exception. Nothing is wired up to real screens in this ticket — it's built and unit-tested in isolation, ready for tickets 02/03 to apply it.

**Blocked by:** None — can start immediately.

**Status:** ready-for-agent

- [x] A shared function exists that wraps a `Flow<T>`, taking a `CrashLogger`, a `source: String` label, and an empty fallback value
- [x] On the wrapped Flow throwing, the mechanism emits the fallback value instead of propagating the exception
- [x] On failure, `CrashLogger.logError` is called exactly once with the given `source` and the caught throwable
- [x] On failure, exactly one `ShowSnackbarMessageEvent` is posted via `GlobalBus.post(...)`, with a generic, fixed message (not derived from the exception)
- [x] If the wrapped Flow throws on multiple consecutive emissions, only one snackbar is posted for that run of failures (not one per failure)
- [x] After a run of failures, a subsequent successful emission allows a following failure to trigger the snackbar again
- [x] Unit tests cover: single failure, repeated consecutive failures (snackbar posted once), recovery after failure followed by a new failure (snackbar posted again), and the successful (non-throwing) case passing through unaffected

**Implementation note:** each new search attempt (e.g. a new keystroke driving `flatMapLatest`) produces a *separate* `Flow` instance, so the "once per error episode" state cannot live inside a single stateless extension call — it would reset on every attempt. Implemented as a `SearchErrorHandler` class (one instance per search surface, constructed with `CrashLogger` + `source`, reused across every search attempt) exposing a `Flow<T>.catchSearchErrors(fallback: T)` extension. `postSnackbar` is an injectable constructor parameter (defaulting to `GlobalBus.post(ShowSnackbarMessageEvent(...))`) so the mechanism is unit-testable without touching the real event bus.
