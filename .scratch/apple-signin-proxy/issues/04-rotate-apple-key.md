# 04: Rotate the Apple key

Parent: audit-fixes/01

**What to build:** The leaked key stops working. A new key exists only on the server.

**Blocked by:** 03; the proxy running in production with the new key

**Status:** done

- [x] A new key was created and installed on the server only
- [x] The old key is revoked (accepted: app versions from before 01 and 02 lose silent refresh and need an update)

## Comments

2026-11-29: the owner marked this done; the agent could not verify it (it has no Apple portal access).
