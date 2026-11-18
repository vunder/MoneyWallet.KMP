# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this
repository.

## Project Overview

Kotlin Multiplatform personal finance app targeting Android (3 store flavors), iOS, and Desktop (
JVM). Package: `ru.alexeystarchikov.moneywallet`.

## Build Commands

```bash
# Android builds by store flavor
./gradlew :androidApp:assembleGoogleDebug
./gradlew :androidApp:assembleGoogleRelease
./gradlew :androidApp:assembleHuaweiRelease
./gradlew :androidApp:assembleRustoreRelease

# Desktop
./gradlew :composeApp:runDesktop

# iOS — open in Xcode
open iosApp/iosApp.xcodeproj

# Build + publish scripts (all stores)
./build-google.sh
./build-huawei.sh
./build-rustore.sh

# Tests
./gradlew allTests                        # all modules and targets (`test` skips composeApp)
./gradlew :composeApp:desktopTest         # fastest loop for shared code; add --tests "*Name*"
./gradlew koverReport                     # coverage report
```

## Module Structure

- `composeApp/` — main KMP module: all shared code plus platform-specific source sets (`commonMain`,
  `androidMain`, `iosMain`, `desktopMain`)
- `androidApp/` — Android shell: `MainActivity`, `AndroidAppInitializer`, store flavor source sets (
  `android-google/`, `android-huawei/`, `android-rustore/`)
- `database/` — Room KMP database (entities, DAOs, migrations)
- `uikit/` — shared UI components
- `core/` — common utilities
- `preferences/` — DataStore-backed settings
- `transactions-kit/`, `projection/`, `loanCalculator/`, `currencies/` — feature modules
- `map/`, `map-google/`, `map-huawei/` — map abstraction + flavor implementations
- `locationkit/`, `locationkit-google/`, `locationkit-huawei/`, `locationkit-rustore/` — location
  abstraction + flavor implementations
- `gradle/libs.versions.toml` — centralized version catalog

## Architecture

**MVVM + Clean Architecture.** Each feature follows: `domain/` → `application/` (use
cases/services) → `presentation/` (Compose UI + ViewModel).

**State management:** Kotlin Flow throughout; `FlowBus` (me.kosert.flowbus) for cross-component
events.

**DI:** Koin 4.2.1. Modules defined in `composeApp/src/commonMain/.../di/`. Initialized in
`AndroidApp.kt` via `initKoin {}`. Platform-specific modules injected per flavor.

**Navigation:** Compose Navigation 2.9.2, routes in `main_screen/MainNavigation`.

**Database:** Room 2.8.4 with KMP SQLite. Schema changes require Room migrations in `database/`.

**Key entry points:**

- `composeApp/.../App.kt` — root composable (all platforms)
- `composeApp/src/androidMain/.../AndroidApp.kt` — Android `Application` class
- `androidApp/.../MainActivity.kt` — Android activity
- `composeApp/.../di/InitKoin.kt` — DI wiring

## Multi-Flavor System

Three Android store flavors (`google`, `huawei`, `rustore`) each provide flavor-specific
implementations of:

- Authentication (MSAL for Google/iOS, HMS for Huawei, token-based for RuStore)
- In-app purchases / subscriptions
- Maps & location services
- App update checks
- Analytics (`AppAnalytics` interface)

The root `build.gradle.kts` conditionally loads Google Services and Huawei plugins based on the
build task name. Flavor source sets live under `androidApp/android-{flavor}/`.

## Key Tech Versions

|                                |              |
|--------------------------------|--------------|
| Kotlin                         | 2.3.20       |
| Compose Multiplatform          | 1.10.3       |
| Android min/target/compile SDK | 26 / 36 / 37 |
| iOS min                        | 16.0         |
| Koin                           | 4.2.1        |
| Room                           | 2.8.4        |
| Ktor                           | 3.4.3        |
| Navigation                     | 2.9.2        |

## Platform Notes

- **iOS version** is auto-synced to `iosApp/Configuration/Version.xcconfig` by the build script.
- **Desktop** uses `jvm("desktop")` KMP target; runs with compose-desktop.
- **expect/actual** pattern used for platform-specific implementations across `androidMain/`,
  `iosMain/`, `desktopMain/`.
- GitHub token for private BigDecimal library must be set in `local.properties`.

## Agent skills

### Issue tracker

Issues live as local markdown files under `.scratch/`. See `docs/agents/issue-tracker.md`.

### Triage labels

Five canonical triage roles mapped to default label strings (applied as ADO tags). See `docs/agents/triage-labels.md`.

### Domain docs

Multi-context layout: `CONTEXT-MAP.md` at root, per-context `CONTEXT.md` and `docs/adr/` per module. See `docs/agents/domain.md`.

## Development Workflow

**Always use TDD (red-green-refactor)** for features and bug fixes (see the `tdd` skill):

1. **Red** — write a failing test first (`commonTest` for shared code) and run it to confirm it fails for the expected reason.
2. **Green** — write the minimum production code to make it pass.
3. **Refactor** — clean up with tests green.

For bug fixes, the first step is a test that reproduces the bug. Run `./gradlew allTests` (or the single-module task) before calling work done.
