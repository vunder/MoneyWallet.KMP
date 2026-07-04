## PRD: Cross-Platform Excel Export in KMP (Android, iOS, Desktop)

- Owner: Aleksei Starchikov
- Date: 2026-06-27
- Status: Draft / Ready for implementation
- Scope: `composeApp` export flow and platform-specific `ExcelDataExporter` implementations

### 1) Problem

Excel export exists on JVM targets (Android/Desktop) via Apache POI and `DataExporter`, but iOS `actual buildExcelDataExporter` is unimplemented (`TODO`).

Current shared export flow also assumes `.xls`, which is tied to the JVM implementation.

Result: no feature parity for iOS and no agreed cross-platform format strategy.

### 2) Goals

- Deliver working Excel export on iOS with the same user flow as Android/Desktop.
- Keep shared caller-facing API stable (`DataExporter`, `buildExcelDataExporter`).
- Make implementation resumable in small stages with clear checkpoints.
- Avoid regressions in existing Android/Desktop export behavior.

### 3) Non-Goals

- Excel import/read support.
- Advanced Excel features (formulas, pivots, macros).
- Full visual styling parity across all platforms in V1.
- Broad refactor unrelated to export parity.

### 4) Current State (As-Is)

- Shared interface: `composeApp/src/commonMain/kotlin/ru/alexeystarchikov/moneywallet/dataExport/DataExporter.kt`
- Factory expect: `composeApp/src/commonMain/kotlin/ru/alexeystarchikov/moneywallet/dataExport/ExcelDataExporter.kt`
- Android actual: `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/dataExport/ExcelDataExporter.kt`
- Desktop actual: `composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/dataExport/ExcelDataExporter.kt`
- iOS actual TODO: `composeApp/src/iosMain/kotlin/ru/alexeystarchikov/moneywallet/dataExport/ExcelDataExporter.kt`
- Shared flow currently writes `*.xls`: `composeApp/src/commonMain/kotlin/ru/alexeystarchikov/moneywallet/preferences/database/application/ExportToDataViewModel.kt`

### 5) Proposed Solution (Recommended)

Standardize on `.xlsx` across all platforms and implement iOS export using a native writer.

- iOS: native writing backend (`libxlsxwriter` via cinterop, or Swift bridge wrapper)
- Android/Desktop: migrate from HSSF (`.xls`) to XSSF (`.xlsx`) or equivalent
- Keep `DataExporter` contract unchanged for the rest of the app

### 6) Alternatives Considered

#### A. Fast unblock: CSV payload behind "Excel export"

- Pros: quickest iOS delivery
- Cons: format mismatch, user expectations risk, tech debt

#### B. Keep `.xls` as universal output

- Pros: minimal JVM change
- Cons: weak iOS support ecosystem, not future-proof

#### C. Proper `.xlsx` migration (Chosen)

- Pros: cross-platform correctness, modern standard
- Cons: moderate migration effort

### 7) Functional Requirements

- Export by date range.
- Export modes:
  - all accounts (aggregate + per-account sheets)
  - single account.
- Respect selected field visibility and order (`ExportField`).
- Include split rows for split transactions.
- Preserve cancellation semantics (`job.isActive`).
- Output files must open in standard spreadsheet apps.

### 8) Technical Requirements

- Implement iOS `actual buildExcelDataExporter`.
- Keep shared orchestration in `ExportToDataViewModel` unchanged from caller perspective.
- Update extension and format assumptions from `.xls` to `.xlsx`.
- Keep errors logged with `CrashLogger` and existing metadata fields.

### 9) UX Requirements

- Existing "Excel export" action remains the same.
- Completion/error/cancel UI states remain unchanged.
- Cancel/error should not leave partial files.

### 10) Milestones (Resume-Friendly)

#### Stage 0 - Decision Freeze

- Confirm `.xlsx` migration and iOS backend choice.
- Exit criteria: decision note added to this document.

Decision note (completed 2026-07-04):

- Output format is `.xlsx` on all platforms.
- iOS backend is `libxlsxwriter` via Kotlin/Native cinterop.
- Android/Desktop will migrate from HSSF (`.xls`) to XSSF (`.xlsx`) during Stage 3.

Rationale:

- `.xlsx` is the modern and widely compatible format for Excel export.
- iOS has no practical JVM option, so a native backend is required.
- `libxlsxwriter` gives a stable writer-focused native API and keeps export logic local in app code.
- Aligning all platforms to `.xlsx` avoids cross-platform behavior and extension mismatch.

#### Stage 1 - iOS Dependency and Interop

- Add iOS dependency and bridge/interops in build config.
- Exit criteria: iOS targets compile with exporter bridge linked.

Status note (completed 2026-07-04):

- Added `libxlsxwriter` as a Swift Package dependency in `composeApp/build.gradle.kts` under `swiftPackageConfig(cinteropName = "cinterop")`.
- Verified generated interop tasks include `cinteropLibxlsxwriterIosArm64` and `cinteropLibxlsxwriterIosSimulatorArm64`.
- Verified cinterop generation succeeds via `./gradlew :composeApp:cinteropLibxlsxwriterIosSimulatorArm64`.

#### Stage 2 - iOS Exporter Implementation

- Implement `exportAllAccounts` and `exportSingleAccount` in `iosMain`.
- Exit criteria: iOS generates valid workbook with expected sheets/columns.

Status note (completed 2026-07-04):

- Implemented iOS `ExcelDataExporter` in `composeApp/src/iosMain/kotlin/ru/alexeystarchikov/moneywallet/dataExport/ExcelDataExporter.kt`.
- Export now creates a real `.xlsx` workbook with `libxlsxwriter`, writes headers and transaction/split rows, and supports all-accounts and single-account modes.
- Export flow writes to a temp `.xlsx`, streams to provided `Sink`, and cleans temp file.
- Added iOS-safe sheet name sanitization and uniqueness handling.
- Verified iOS compilation succeeds via `./gradlew :composeApp:compileKotlinIosSimulatorArm64`.

#### Stage 3 - JVM Alignment

- Move Android/Desktop writer to `.xlsx` output.
- Exit criteria: exported content remains behavior-equivalent.

Status note (completed 2026-07-04):

- Migrated Android and Desktop exporters from `HSSFWorkbook` to `XSSFWorkbook`.
- Updated POI API usage to modern style (`headerFont.setBold(true)`).
- Replaced legacy bundled `composeApp/libs/poi-3.7.jar` with Gradle-managed dependency `org.apache.poi:poi-ooxml`.
- Added version catalog entries for POI in `gradle/libs.versions.toml` and wired dependency in `composeApp/build.gradle.kts` for `androidMain` and `desktopMain`.
- Verified compilation via:
  - `./gradlew :composeApp:compileAndroidMain`
  - `./gradlew :composeApp:compileKotlinDesktop`

#### Stage 4 - Shared Flow Update

- Change filename extension and format-specific assumptions in common code.
- Exit criteria: shared flow produces `.xlsx` everywhere.

Status note (completed 2026-07-04):

- Updated shared export filename extension from `.xls` to `.xlsx` in `ExportToDataViewModel`.
- Updated Excel share MIME type from `application/vnd.ms-excel` to `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet` in `DatabaseImportExportPreferencesContent`.
- Verified cross-target compilation for shared changes via:
  - `./gradlew :composeApp:compileKotlinIosSimulatorArm64`
  - `./gradlew :composeApp:compileAndroidMain`
  - `./gradlew :composeApp:compileKotlinDesktop`

#### Stage 5 - QA and Hardening

- Run cross-platform validation and edge-case checks.
- Exit criteria: no blocker bugs for release.

Status note (in progress 2026-07-04):

- Completed automated verification:
  - `./gradlew :composeApp:compileKotlinIosSimulatorArm64`
  - `./gradlew :composeApp:compileAndroidMain`
  - `./gradlew :composeApp:compileKotlinDesktop`
  - `./gradlew :composeApp:testAndroidHostTest --tests "*ExportDataResolverUnitTest" --tests "*DataExportPreferenceAccessorImplUnitTest"`
- Verified there are no remaining `.xls` filename assumptions or legacy Excel MIME usages in `composeApp/src`.
- Remaining manual QA (required before closing Stage 5):
  - export on iOS (all accounts and single account), open in Numbers/Excel
  - export on Android, share/open exported `.xlsx`
  - export on Desktop, open exported `.xlsx` in Excel/LibreOffice
  - cancellation and large dataset smoke checks
- Manual checklist created: `Docs/specs/Cross-Platform-Excel-Export-QA-Checklist.md`.

### 11) Acceptance Criteria

- iOS exports work for all-accounts and single-account modes.
- Files open without corruption warnings in Excel/Numbers/LibreOffice.
- Field order and visibility match selected export options.
- Split rows are preserved.
- Cancellation removes partial files.
- Android/Desktop remain fully functional post-migration.

### 12) Test Plan

- Happy paths: all accounts and single account exports.
- Data coverage: empty optional fields, tags, notes, contacts, transfer cases, split-heavy data.
- Edge cases: duplicate/invalid sheet names, long sheet names, large row counts.
- Resilience: cancellation and controlled exception paths.
- Cross-platform validation: open generated files on iOS, Android, Desktop and office suites.

### 13) Risks and Mitigations

- iOS interop complexity
  - Mitigation: isolate backend in `iosMain`, keep shared API stable.
- JVM regressions during `.xlsx` migration
  - Mitigation: compare row-level output before/after migration.
- Large dataset memory/performance
  - Mitigation: retain batch DB reads and monitor export timing/memory.
- Platform behavior drift
  - Mitigation: share row mapping logic where possible.

### 14) Rollout Strategy

- Ship via existing export entry point.
- Run internal QA on all three targets before release.
- Monitor crash logs filtered by `Source = ExcelExport`.

### 15) Open Decisions

- iOS backend: `libxlsxwriter` cinterop vs Swift wrapper.
- V1 formatting parity level on iOS (headers/date formats).
- Whether export logic dedup is in-scope for this PR or follow-up.

### 16) Progress Tracker (Use This to Resume Later)

- [x] Stage 0 decision note complete
- [x] Stage 1 iOS dependency/interop wired
- [x] Stage 2 iOS exporter complete
- [x] Stage 3 Android/Desktop `.xlsx` migration complete
- [x] Stage 4 shared flow updated to `.xlsx`
- [ ] Stage 5 QA matrix complete
- [ ] Release verification complete

### 17) Session Resume Notes

When resuming, start from the first unchecked item in section 16 and update this document with:

- what changed,
- what remains,
- any blockers,
- links to touched files and PR/commit identifiers.

Latest update (2026-07-04):

- Stage 0 completed: `.xlsx` selected, iOS backend `libxlsxwriter` selected.
- Stage 1 completed: dependency wired and iOS cinterop generation verified.
- Stage 2 completed: iOS exporter implemented and iOS compilation verified.
- Stage 3 completed: Android/Desktop exporters migrated to `.xlsx` with POI OOXML.
- Stage 4 completed: common export flow switched to `.xlsx` extension and MIME type.
- Stage 5 in progress: automated compile/tests passed; manual cross-platform export/open checks pending.
- Touched files: `composeApp/build.gradle.kts`, `gradle/libs.versions.toml`, `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/dataExport/ExcelDataExporter.kt`, `composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/dataExport/ExcelDataExporter.kt`, `composeApp/src/iosMain/kotlin/ru/alexeystarchikov/moneywallet/dataExport/ExcelDataExporter.kt`, `composeApp/src/commonMain/kotlin/ru/alexeystarchikov/moneywallet/preferences/database/application/ExportToDataViewModel.kt`, `composeApp/src/commonMain/kotlin/ru/alexeystarchikov/moneywallet/preferences/database/presentation/DatabaseImportExportPreferencesContent.kt`, `Docs/specs/Cross-Platform-Excel-Export-PRD.md`.
