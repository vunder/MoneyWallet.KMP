# PRD: Compose UI Test Coverage

Status: done

## Problem Statement

The app has strong unit-test coverage for ViewModels and use cases, but no UI-level tests for composable screens. This means regressions in how screens render state — empty lists, filled lists, form validation, navigation callbacks — are invisible to CI. A developer changing a screen composable has no automated signal that the visible behavior broke.

## Solution

Add `runComposeUiTest`-based tests for the highest-value screens, following the pattern already established by `CurrencyListScreenTest`. Tests live in the `commonTest` source set so they run on JVM (no emulator required) in CI via the existing desktop test runner, and on-device on Android.

Each test mocks DAO interfaces using Mokkery, constructs a real ViewModel, and exercises the composable through the Compose semantic tree. No new dependencies are required — `org.jetbrains.compose.ui:ui-test` is already declared in the version catalog.

## User Stories

1. As a developer, I want a failing test when a screen no longer renders its list items, so that I catch regressions before they reach users.
2. As a developer, I want a failing test when the empty state is missing from a screen, so that I know the UI correctly handles an empty data set.
3. As a developer, I want a failing test when a navigation callback is not triggered on the expected user action, so that I catch broken navigation flows.
4. As a developer, I want a failing test when a form field is missing from a transaction edit screen, so that I catch accidental removal of required input fields.
5. As a developer, I want UI tests to run without an emulator or device, so that CI feedback is fast and unconditional.
6. As a developer, I want UI tests to use the same source set (`commonTest`) as existing tests, so that there is no new infrastructure to configure.
7. As a developer, I want each new screen test to follow the same DAO-mock → ViewModel → Composable pattern, so that tests are easy to understand and extend.
8. As a developer, I want the dashboard screen to have a test that asserts balances are rendered when accounts exist, so that I have confidence in the app's most prominent surface.
9. As a developer, I want the dashboard screen to have a test that asserts an empty/zero state when no accounts exist, so that I know the home screen degrades gracefully.
10. As a developer, I want the transaction edit screen to have a test that asserts all required fields are rendered, so that form regressions are caught automatically.
11. As a developer, I want the transaction edit screen to have a test that asserts the save action triggers the expected callback, so that the primary action is covered.
12. As a developer, I want the accounts list screen to have a test that renders account items, so that the most-used list screen has baseline coverage.
13. As a developer, I want the accounts list screen to have a test for the empty state, so that I know it doesn't crash when no accounts exist.
14. As a developer, I want the budget list screen to have a test that renders budget items, so that the budget feature has UI regression coverage.
15. As a developer, I want the budget details screen to have a test asserting budget progress is rendered, so that the core budget metric is covered.
16. As a developer, I want tests that assert only on visible, semantic-tree properties (text, content descriptions, display state), so that tests remain stable across internal refactors.
17. As a developer, I want each test to set up its own independent state via Mokkery mocks, so that tests are isolated and do not share mutable state.
18. As a developer, I want CI to run UI tests as part of `./gradlew test`, so that no additional CI step is needed to get coverage.
19. As a developer, I want `CompositionLocalProvider` used where screens require app-level locals (e.g. `LocalSnackbarHostState`), so that tests don't crash on missing providers.
20. As a developer, I want each test file to cover exactly one screen, so that failures are immediately attributable to the right screen.

## Implementation Decisions

- **Test location:** All new test files go under `composeApp/src/commonTest/kotlin/ru/alexeystarchikov/moneywallet/{feature}/presentation/` following the naming convention `{ScreenName}Test.kt`.

- **Mock boundary:** DAO interfaces (`IMoneyWalletDatabase` and the individual DAO interfaces it exposes) are mocked with Mokkery. Real ViewModels are constructed with these mocked dependencies. No real Room database is used.

- **Test runner:** `runComposeUiTest` from `org.jetbrains.compose.ui:ui-test` (already in the catalog). Tests use `setContent {}`, then assert on the semantic tree via `onNodeWithText`, `assertIsDisplayed`, `assertDoesNotExist`, `performClick`, etc.

- **Composition locals:** Screens that consume `LocalSnackbarHostState` or other app-scoped locals must wrap content in `CompositionLocalProvider` inside `setContent {}`, matching the pattern in `CurrencyListScreenTest`.

- **Navigation:** Navigation callbacks (`onBack`, `onNavigate`, etc.) are passed as captured lambdas (e.g. a `var wasCalled = false` flag), then asserted after a simulated interaction.

- **Tier 1 screens (first wave):**
  1. `TransactionEditScreen` — highest user-facing complexity; covers form rendering, validation state, save action callback
  2. `DashboardScreen` — app entry point; covers balance display, recent transactions list, empty state
  3. `AccountsListScreen` — core account list; covers list render, empty state, item tap callback
  4. `BudgetListScreen` — budget overview; covers list render, empty state
  5. `BudgetDetailsScreen` — budget progress; covers progress indicator rendering

- **Standard test cases per screen:** (1) happy-path list renders, (2) empty state, (3) primary interaction triggers callback. Additional cases added where a screen has notable complexity (e.g. form validation, split transaction toggle).

- **No new dependencies:** All required libraries (`ui-test`, `mokkery`, `kotlinx-coroutines-test`) are already declared. No version catalog changes needed.

## Testing Decisions

- **What makes a good test:** Assert only on externally visible, semantic-tree behavior — text visible on screen, display state of nodes, callbacks triggered. Do not assert on internal ViewModel state, private fields, or implementation details. A test should remain green through any internal refactor that doesn't change visible behavior.

- **Screens under test:** The five Tier 1 screens listed in Implementation Decisions. `CurrencyListScreen` already has coverage and serves as prior art.

- **Prior art:** `composeApp/src/commonTest/kotlin/ru/alexeystarchikov/moneywallet/currencies/presentation/CurrencyListScreenTest.kt` — the canonical example. New tests must follow its structure exactly (mock DAOs → build real ViewModel in a `buildViewModel()` helper → `runComposeUiTest { setContent { } }` → assert).

- **Flow emission:** Where ViewModel state is driven by a DAO flow, mock the DAO to `returns flowOf(...)` with the desired data. Use `every { observeAll() } returns flowOf(list)` pattern from Mokkery.

- **Coroutine context:** `runComposeUiTest` manages its own coroutine scope; no manual `runTest` wrapping needed.

## Out of Scope

- **Espresso / instrumented tests:** Android-only, slow, require emulator. The Compose UI test approach on JVM already covers the same surface.
- **Robolectric:** Superseded by `runComposeUiTest` on JVM for Compose screens.
- **Maestro / end-to-end tests:** E2E requires a running backend and real device. Premature until the unit and UI layers are solid.
- **Screenshot / paparazzi tests:** No CI baseline infrastructure exists. Not blocked by this PRD but a separate initiative.
- **Tier 2 / Tier 3 screens:** (`CategoriesCatalogScreen`, `AccountEditScreen`, `TransactionsListScreen`, `PrefsScreen`, etc.) are out of scope for this first wave but follow the same pattern when added later.
- **iOS-specific UI tests:** XCTest / XCUITest coverage is a separate effort.
- **Multi-flavor Android UI tests:** Flavor-specific screens (auth, IAP, maps) are out of scope.

## Further Notes

- Run locally with `./gradlew :composeApp:desktopTest` (JVM, fast, no emulator) or `./gradlew test` for all modules.
- The existing `desktopTest` CI step already runs `commonTest`-placed tests; no CI YAML changes are needed.
- `@OptIn(ExperimentalTestApi::class)` is required on each test class because `runComposeUiTest` is still experimental in the current compose-ui-test version.
- Kover will automatically pick up the new tests for coverage reporting via `./gradlew koverReport`.
