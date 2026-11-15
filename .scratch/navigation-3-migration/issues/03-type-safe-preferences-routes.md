# 03 — Convert preferences string routes to type-safe routes

**What to build:** Replace the 17 string-route destinations in `preferences/PreferencesNavigation.kt` with `@Serializable` route classes (still on Nav2), including the `mode`, `scrollTo` and other `StringType` arguments. `PlatformSpecificPreferenceSection.navigationRoute: String` becomes a typed key, e.g. a `PrefsRoutes.PlatformSection(id: String)` route, or a per-section `@Serializable` object provided by the platform implementation. Update the four implementations: `NotificationsPreferencesSection` (android), `BGTasksPreferencesSection` (ios), `UpdatesPreferenceSection` (desktop) and `ShortcutsPreferenceSection` (common). Deep links `backup-sign-in-error`, `quota-error` and `transactions_preferences?scrollTo=…` must keep working.

**Blocked by:** None — can start immediately.

**Status:** needs-triage

- [x] No string-route destinations remain in `PreferencesNavigation.kt`
- [x] `PlatformSpecificPreferenceSection` has no `String` route property
- [x] All three preference deep links still work (manual check)
- [x] Android (all flavors), iOS and desktop compile

## Comments

**Implementation (branch `feature/nav-3-phase-1-typed-routes`, reused for phase 1):**
- `PrefsScreen` (string routes) has been replaced by the `@Serializable sealed interface PrefsRoutes` in `preferences/domain/PrefsRoutes.kt`, which covers all 17 destinations plus the `Root` graph. As in 01/02, the `@SerialName`s keep the former route strings.
- Optional query arguments are nullable properties with `null` defaults, so Nav2 still generates the same query patterns (e.g. `prefs-transactions?scrollTo={scrollTo}`, `prefs-shortcut-edit?shortcutId={shortcutId}`). `SecurityPinEnter.mode` stays a `String` with a `pinEnterMode` getter.
- **Platform sections:** there is now one typed route, `PrefsRoutes.PlatformSection(name)`, and `PreferencesNavigation` resolves it to the section whose existing `name` matches (`notifications`, `shortcuts`, `updates`, `bg-tasks`). `navigationRoute` was removed from the interface and from all four implementations, and `PreferenceScreen.Custom` now carries the section `name`. `Preferences(modifier, backStackEntry, navController)` is unchanged; issue 07 replaces it.
- **Scope correction:** the `backup-sign-in-error` and `quota-error` deep links are not part of preferences. They are already typed routes (`MainRoutes.BackupSignInError` / `MainRoutes.QuotaError`) in `MainNavigation`, so nothing changes for them here. The three preference deep links are `transactions_preferences?scrollTo=…`, `database_preferences?scrollTo=…&notificationId=…` and `sync_preferences?action=…&notificationId=…`. Their patterns live on the routes (`PrefsRoutes.*.DEEP_LINK`) and are unchanged.
- **Analytics screen-name changes** (cannot be avoided with typed arguments):
  - `prefs-database` → `prefs-database?scrollTo={scrollTo}&notificationId={notificationId}` and `prefs-synchronization` → `prefs-synchronization?action={action}&notificationId={notificationId}`. Their deep-link-only arguments are now part of the route.
  - Platform sections: `prefs-notifications` / `prefs-shortcuts` / `prefs-updates` / `prefs-bg-tasks` → `prefs-section/{name}`. The section name is still reported as the `name` property.
  - `prefs-security-pin-enter?mode={mode}` → `prefs-security-pin-enter/{mode}`, because `mode` is required.
- Removed a stale commented-out Shortcuts screen block that still referenced `PrefsScreen` (that screen now lives in `ShortcutsPreferenceSection`).
- Tests: `PrefsRoutesTest` (new, 4 tests). `:composeApp:desktopTest` (1288 tests) and `./gradlew test` pass, and `compileKotlinIosSimulatorArm64` compiles.

**Manual verification:**
- [x] `mwapp://prefs/transactions_preferences?scrollTo=fns_login_key` deep link
- [x] `mwapp://prefs/database_preferences?...` deep link
- [x] `mwapp://prefs/sync_preferences?...` deep link
- [x] Platform section: Shortcuts (Android)
- [x] Platform section: Shortcuts (iOS)
- [x] Platform section: Updates (desktop)
- [x] Platform section: Notifications (Android)
- [x] Platform section: BG tasks (iOS)
