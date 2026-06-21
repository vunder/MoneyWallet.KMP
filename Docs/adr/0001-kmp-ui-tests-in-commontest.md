# ADR-0001: KMP UI Tests Live in commonTest Using Compose Multiplatform Test API

## Status
Accepted

## Context
The project targets Android, iOS, and Desktop JVM. We wanted to add Compose UI interaction tests (not screenshot tests, not E2E). The question was where they should live:

- `androidTest` — instrumented tests, Android-only, requires emulator, slower CI
- `androidHostTest` — Robolectric-based, Android-only, JVM but Android-specific
- `commonTest` — runs on all enabled targets sharing the same test code

## Decision
UI tests live in `commonTest` using `runComposeUiTest {}` from `compose.uiTest`.

For the first iteration, only the Desktop JVM target runs them (`./gradlew :composeApp:desktopTest`). iOS has no Compose UI test implementation but the dependency compiles cleanly via expect/actual stubs.

Android coverage is deferred until Robolectric is wired into `androidHostTest`.

## Consequences
- One test file, one set of assertions, runs on Desktop today and Android later without duplication.
- Tests run on JVM with no emulator — fast and CI-friendly.
- Assertions target semantics (node text, content descriptions), not pixels — no golden image maintenance.
- Adding Android: set `isReturnDefaultValues = true` (already done in `withHostTest`) and add Robolectric dependencies to `androidHostTest`.
