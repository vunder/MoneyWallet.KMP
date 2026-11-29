# 04: Rotate the Apple key

Parent: audit-fixes/01

**What to build:** The leaked key stops working. A new key exists only on the server.

**Blocked by:** 03; the proxy running in production with the new key

**Status:** ready-for-human (the owner revokes the key in the Apple developer portal)

- [ ] A new key was created and installed on the server only
- [ ] The old key is revoked (accepted: app versions from before 01 and 02 lose silent refresh and need an update)
