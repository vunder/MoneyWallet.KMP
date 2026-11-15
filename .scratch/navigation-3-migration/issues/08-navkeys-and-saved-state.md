# 08 — Make all routes NavKeys and register them for saved state

**What to build:** Add `navigation3-runtime` (via the existing catalog entries) to the modules that own routes. Make every route class/object implement `NavKey`. Each module exposes a `SerializersModule` fragment that registers its keys polymorphically (e.g. `val reportsNavKeys = SerializersModule { polymorphic(NavKey::class) { subclass(ReportRoutes.ReportScreen::class) … } }`), and `composeApp` combines them into one `navSavedStateConfig: SavedStateConfiguration`. Nav2 keeps working unchanged, because `NavKey` is just a marker interface.

Also remove argument types that Nav3 no longer needs: `helpers/NavTypeExtensions.kt` (`typeMapOf`) can go once the keys carry `@Serializable` properties directly. Keep it until 09 if Nav2 still needs the type maps.

TDD: write the round-trip test first. Encode and decode a list containing one instance of **every** key through `navSavedStateConfig` (run it on the desktop/JVM test target; also run it on iOS if feasible). The test must fail when a key is not registered.

**Blocked by:** 01, 02, 03.

**Status:** needs-triage

- [ ] Every `@Serializable` route implements `NavKey`
- [ ] Each route-owning module exposes its key `SerializersModule`, and `composeApp` combines them
- [ ] The round-trip test covers all keys and is green
- [ ] Compatibility of `cmp-navigation3` with CMP 1.10.3 / Kotlin 2.3.20 confirmed on Android, iOS and desktop builds
