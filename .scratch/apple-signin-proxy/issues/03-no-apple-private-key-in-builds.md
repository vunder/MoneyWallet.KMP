# 03: No Apple private key in builds

Parent: audit-fixes/01

**What to build:** No app binary contains the Apple private key, and the build no longer needs it.

**Blocked by:** 01, 02

**Status:** ready-for-agent

- [ ] The `APPLE_PRIVATE_KEY` BuildKonfig field and the key ID field are removed, along with their Gradle, `local.properties`, CI and build-script inputs
- [ ] All three Android flavors and desktop build without the key present
- [ ] A check (script or documented command) confirms a release APK and desktop JAR contain no PEM or private key material
