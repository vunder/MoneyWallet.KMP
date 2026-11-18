# 08 — Make all routes NavKeys and register them for saved state

**What to build:** Add `navigation3-runtime` (via the existing catalog entries) to the modules that own routes. Make every route class/object implement `NavKey`. Each module exposes a `SerializersModule` fragment that registers its keys polymorphically (e.g. `val reportsNavKeys = SerializersModule { polymorphic(NavKey::class) { subclass(ReportRoutes.ReportScreen::class) … } }`), and `composeApp` combines them into one `navSavedStateConfig: SavedStateConfiguration`. Nav2 keeps working unchanged, because `NavKey` is just a marker interface.

Also remove argument types that Nav3 no longer needs: `helpers/NavTypeExtensions.kt` (`typeMapOf`) can go once the keys carry `@Serializable` properties directly. Keep it until 09 if Nav2 still needs the type maps.

TDD: write the round-trip test first. Encode and decode a list containing one instance of **every** key through `navSavedStateConfig` (run it on the desktop/JVM test target; also run it on iOS if feasible). The test must fail when a key is not registered.

**Blocked by:** 01, 02, 03.

**Status:** needs-triage

- [x] Every `@Serializable` route implements `NavKey`
- [x] Each route-owning module exposes its key `SerializersModule`, and `composeApp` combines them
- [x] The round-trip test covers all keys and is green
- [x] Compatibility of `cmp-navigation3` with CMP 1.10.3 / Kotlin 2.3.20 confirmed on Android, iOS and desktop builds (actual toolchain: CMP 1.12.2 / Kotlin 2.4.10, see below)

## Comments

**Implementation (branch `feature/nav-3-phase-3-navkeys`, stacked on `feature/nav-3-phase-2-seams`):**
- **Actual toolchain:** the project is on Kotlin 2.4.10, Compose Multiplatform 1.12.2 and kotlinx-serialization 1.12.0, not the 1.10.3 / 2.3.20 in CLAUDE.md and the PRD. The catalog's Nav3 entries are the latest stable versions: `navigation3-ui` 1.2.0 (JetBrains), `lifecycle-viewmodel-navigation3` 2.11.0 and `savedstate` 1.4.0.
- **Compatibility finding — `NavKey` comes from Google's artifact.** `org.jetbrains.androidx.navigation3:navigation3-runtime` does not exist: the build failed with "Could not find …navigation3-runtime:1.2.0". JetBrains publishes only the UI part. Its `navigation3-ui:1.2.0` module metadata (Maven Central) depends on **`androidx.navigation3:navigation3-runtime:1.2.0`**, Google's multiplatform artifact. The catalog now has `navigation3-runtime = { module = "androidx.navigation3:navigation3-runtime", version.ref = "navigation3-runtime" }` with its own `navigation3-runtime = "1.2.0"` version key, which must stay equal to what `cmp-navigation3` requires (Studio suggests 1.2.1; don't bump it independently).
- `navigation3-runtime` was added to `composeApp`, `currencies`, `loanCalculator`, `projection` and `reports`, next to `navigation-compose`.
- **Every destination route is now a `NavKey`:**
  - The sealed roots `AccountRoutes`, `AccountDetailsRoutes`, `AuthRoutes`, `BudgetRoutes`, `MainRoutes`, `RootRoutes`, `PrefsRoutes`, `TransactionEditRoutes`, `TransactionsRoutes`, `ReportRoutes` and `CurrencyRoutes` extend `NavKey`.
  - `TransactionEditRoutes.Amount`, `AmountSplit` and `SplitEdit` did not extend `TransactionEditRoutes`; now they do.
  - In `loanCalculator` and `projection`, `Routes` was a plain `internal class` used as a namespace. It is now an `internal sealed interface Routes : NavKey`, and the call sites (`Routes.LoanCalculator`, …) are unchanged.
  - Nav2 is unaffected: `NavKey` is a marker interface, and the serial names (= route patterns) don't change.
- **Registration.** Each module exposes a `SerializersModule` fragment (`reportsNavKeys`, `currenciesNavKeys`, `loanCalculatorNavKeys`, `projectionNavKeys`) using `subclassesOfSealed(Root.serializer())`, so a new subclass of an existing root is registered automatically. `composeApp/.../navigation/NavSavedStateConfig.kt` registers composeApp's roots and combines everything into `navSavedStateConfig: SavedStateConfiguration`.
- `NavTypeExtensions.kt` / `typeMapOf` stay until issue 09, because Nav2 still needs the type maps.
- **Tests:** `NavSavedStateConfigTest` (new, 2 tests).
  - *Every route is registered:* reads every subclass of every public root from its sealed `SerialDescriptor`, plus the 6 internal routes of other modules by serial name, and compares them with what the module actually registers under `NavKey` (via `SerializersModuleCollector`). No list of instances to maintain.
  - *Round trip:* a back stack with one key from each root, including arguments (e.g. `Editor`, `InterestSetup`, `TransactionLocation` with doubles, `PrefsRoutes.Database`), is saved and restored with `encodeToSavedState` / `decodeFromSavedState` through `navSavedStateConfig`.
  - **Mutation check:** with the `BudgetRoutes` registration commented out, both tests fail and list exactly the missing `BudgetRoutes.*` keys; with it restored, both pass.
- **Test runs / compatibility:**
  - The full `:composeApp:desktopTest` (1332) and `:reports:desktopTest` pass.
  - `./gradlew test` passes (Android, all flavors).
  - `compileKotlinIosSimulatorArm64` **and** `compileKotlinIosArm64` compile.

  So `navigation3-runtime` 1.2.0, `NavKey`, `subclassesOfSealed` and `SavedStateConfiguration` work on Android, desktop and iOS (simulator + device).
- **Pre-existing flaky test, not caused by this issue:** `TransactionEditViewModelUnitTest` fails intermittently, a different test each time. Seen: `AccountIdInTransaction - should not mark changed when setting transaction with valid account` and `should use first account when account is empty`. Re-running the class gave 1 failure in 3 runs, and the full suite then passed. These tests read a flow (`hasChanges.first()`, …) right after triggering asynchronous loading. Worth a separate issue.
- **IDE:** after the catalog change the IDE needs a Gradle sync. One sync failed while the catalog still had the non-existent JetBrains coordinate.
- **New root rule for issue 09+:** a new route *hierarchy* (a new sealed root) must be added to its module's fragment and to the test's root list; new subclasses of existing roots need nothing.
