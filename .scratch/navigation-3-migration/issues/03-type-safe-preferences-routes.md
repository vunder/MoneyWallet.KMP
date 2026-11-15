# 03 — Convert preferences string routes to type-safe routes

**What to build:** Replace the 17 string-route destinations in `preferences/PreferencesNavigation.kt` with `@Serializable` route classes (still on Nav2), including the `mode`, `scrollTo` and other `StringType` arguments. `PlatformSpecificPreferenceSection.navigationRoute: String` becomes a typed key, e.g. a `PrefsRoutes.PlatformSection(id: String)` route, or a per-section `@Serializable` object provided by the platform implementation. Update the four implementations: `NotificationsPreferencesSection` (android), `BGTasksPreferencesSection` (ios), `UpdatesPreferenceSection` (desktop) and `ShortcutsPreferenceSection` (common). Deep links `backup-sign-in-error`, `quota-error` and `transactions_preferences?scrollTo=…` must keep working.

**Blocked by:** None — can start immediately.

**Status:** needs-triage

- [ ] No string-route destinations remain in `PreferencesNavigation.kt`
- [ ] `PlatformSpecificPreferenceSection` has no `String` route property
- [ ] All three preference deep links still work (manual check)
- [ ] Android (all flavors), iOS and desktop compile
