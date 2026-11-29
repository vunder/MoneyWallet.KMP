# 02: Desktop Apple sign-in goes through the backend proxy

Parent: audit-fixes/01 (Apple signing key is built into the app)

**What to build:** On Desktop, Apple sign-in and the silent token refresh keep working, but the app no longer builds a `client_secret`. The authorization code and the refresh token are sent to the backend proxy, which adds the secret and forwards the request to Apple. The app keeps using Apple's `id_token` as the bearer token for the API.

Proxy contract (agreed): `POST /auth/apple/token` with JSON `{ "grant_type": "authorization_code", "code": "…" }` or `{ "grant_type": "refresh_token", "refresh_token": "…" }`; returns Apple's token JSON unchanged (`id_token`, `refresh_token`, `error`). The `redirect_uri` stays the existing Apple relay URL (fixed server-side).

**Blocked by:** None (can start immediately; test against a mocked proxy). The end-to-end check needs the deployed proxy. Independent of 01.

**Status:** ready-for-agent

- [ ] Code exchange and refresh call the proxy; the app makes no direct calls to Apple's token endpoint
- [ ] The authorize request sends `state` and `nonce`; a callback with a mismatched `state` is rejected, and the `nonce` in the `id_token` is checked
- [ ] The Desktop client-secret generator and its tests are deleted
- [ ] The stored refresh token (and the cached `id_token`) is encrypted at rest (OS keychain where available); existing plaintext values are migrated or cleared, so the user signs in again at most once
- [ ] Proxy error or network failure leaves the user signed out cleanly, with no crash and nothing logged that contains a code or token
- [ ] Tests cover the exchange, refresh, `state` mismatch and proxy error paths
- [ ] Apple sign-in verified on a real Desktop build against the deployed proxy
