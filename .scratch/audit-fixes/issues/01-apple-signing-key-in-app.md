# 01: Apple signing key is built into the app

**What to build:** Sign in with Apple keeps working on Android and desktop, but the Apple `.p8`
private key is no longer compiled into any app binary. Today the key is injected into BuildKonfig
and ships in every APK/JAR; anyone can extract it and mint client secrets for our services ID. The
client secret (or the whole code exchange) must be produced server-side.

**Blocked by:** None (can start immediately)

**Status:** ready-for-human (needs a server decision and key revocation in the Apple developer
portal)

- [ ] Old Apple key revoked; new key lives only on the server
- [ ] No `APPLE_PRIVATE_KEY` build field remains; a decompiled release APK/JAR contains no private
  key
- [ ] Apple sign-in succeeds on Android and desktop
