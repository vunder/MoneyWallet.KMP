# 03: No Apple private key in builds

Parent: audit-fixes/01

**What to build:** No app binary contains the Apple private key, and the build no longer needs it.

**Blocked by:** 01, 02

**Status:** done

- [x] The `APPLE_PRIVATE_KEY` BuildKonfig field and the key ID field are removed, along with their Gradle, `local.properties`, CI and build-script inputs
- [x] All three Android flavors and desktop build without the key present
- [x] A check (script or documented command) confirms a release APK and desktop JAR contain no PEM or private key material

## Comments

2026-11-29: done in commit eb141aa8f.
- Verified on debug builds of all three flavors and the desktop .app, including a build with a fake key passed via -P.
- Owner to do: run `scripts/check-no-apple-key.sh` on the release artifacts; optionally add it to CI; delete the APPLE_PRIVATE_KEY, APPLE_KEY_ID and APPLE_TEAM_ID CI variables.
