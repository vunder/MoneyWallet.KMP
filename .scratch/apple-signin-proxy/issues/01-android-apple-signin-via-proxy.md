# 01: Android Apple sign-in goes through the backend proxy

Parent: audit-fixes/01 (Apple signing key is built into the app)

**What to build:** On Android, Apple sign-in and the silent token refresh keep working, but the app no longer builds a `client_secret`. The authorization code and the refresh token are sent to the backend proxy, which adds the secret and forwards the request to Apple. The app keeps using Apple's `id_token` as the bearer token for the API.

Proxy contract (agreed): `POST /auth/apple/token` with JSON `{ "grant_type": "authorization_code", "code": "…" }` or `{ "grant_type": "refresh_token", "refresh_token": "…" }`; returns Apple's token JSON unchanged (`id_token`, `refresh_token`, `error`). The `redirect_uri` stays the existing Apple relay URL (fixed server-side).

**Blocked by:** None (can start immediately; test against a mocked proxy). The end-to-end check needs the deployed proxy. Independent of 02.

**Status:** done

- [x] Code exchange and refresh call the proxy; the app makes no direct calls to Apple's token endpoint
- [x] The authorize request sends `state` and `nonce`; a callback with a mismatched `state` is rejected, and the `nonce` in the `id_token` is checked
- [x] The Android client-secret generator and its tests are deleted
- [x] The stored refresh token (and the cached `id_token`) is encrypted at rest (Keystore-backed); existing plaintext values are migrated or cleared, so the user signs in again at most once
- [x] Proxy error or network failure leaves the user signed out cleanly, with no crash and nothing logged that contains a code or token
- [ ] Tests cover the exchange, refresh, `state` mismatch and proxy error paths
- [ ] Apple sign-in verified on a real Android build against the deployed proxy

## Comments

2026-11-29: done in commit for ticket 01 (Android routed through the proxy, nonce check, Keystore AES-GCM token storage).
- Open: there are no layer-level tests for state mismatch, nonce mismatch or legacy-token clearing (the layer needs Android `Context`). Exchange, refresh and proxy errors are covered by `AppleTokenProxyClientTest`.
- Open: device check against the deployed proxy. This also confirms Apple returns the raw `nonce` in the web flow.
