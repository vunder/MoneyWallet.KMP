# Apple ID Sign-In for JVM Desktop

**Date:** 2026-05-10  
**Status:** Approved  
**Scope:** Add `SyncAuthProvider.Apple` support to the JVM (desktop) target

---

## Overview

The iOS target uses native `ASAuthorizationController` for Apple ID sign-in. The JVM desktop target has no Apple ID support — only Microsoft (MSAL) and Yandex auth exist. This spec adds a `JVMAppleAuthLayer` that implements the Apple OAuth 2.0 web flow using a browser + local HTTP callback server.

---

## Prerequisites (one-time setup)

These must be configured in Apple Developer before implementation:

1. **Services ID** — register a new identifier (type: Services ID), e.g. `com.moneywallet.service`. Enable "Sign in with Apple" and configure the domain + redirect URI.
2. **Private key** — create an ES256 key with "Sign in with Apple" enabled. Download the `.p8` file. Note the Key ID.
3. **Redirect URI** — register `https://your-domain.com/apple-callback` (exact match).
4. **Domain relay** — deploy a redirect on your domain:
   ```nginx
   location /apple-callback {
       return 302 http://localhost:38472$request_uri;
   }
   ```
   Apple posts the auth code to this URL; the relay forwards it to the local callback server.

---

## Configuration

Add to `local.properties` (never committed):

```properties
apple.services.id=com.your.service.id
apple.team.id=XXXXXXXXXX
apple.key.id=XXXXXXXXXX
apple.private.key=MIGHAgEAMBMGByqGSM49...   # stripped .p8 contents (no headers/newlines)
apple.callback.port=38472
apple.relay.url=https://your-domain.com/apple-callback
```

Expose via `BuildConfig` in the desktop build configuration.

---

## Components

### `JVMAppleAuthLayer`
**Location:** `composeApp/src/desktopMain/.../synchronization/data/service/JVMAppleAuthLayer.kt`

Implements `SynchronizationAuthenticationProvider`. Owns the full OAuth flow:
- Reads/writes DataStore for token persistence
- Delegates to `AppleCallbackServer` for the local HTTP listener
- Delegates to `AppleClientSecretGenerator` for JWT signing
- Uses Ktor client for the token exchange POST

`syncProvider` = `SyncAuthProvider.Apple`

DataStore keys (shared with iOS for consistency):
- `apple_auth_identity_token`
- `apple_auth_user_id`
- `apple_auth_refresh_token` (desktop-only, for silent refresh)

### `AppleCallbackServer`
**Location:** same package (or nested object)

Wraps `com.sun.net.httpserver.HttpServer` (JDK built-in, no new deps).
- Starts on `APPLE_CALLBACK_PORT`; on conflict tries `APPLE_CALLBACK_PORT + 1`
- Returns auth code + state via `CompletableDeferred<Map<String, String>>`
- Serves a minimal "Authentication complete — you can close this window" HTML response
- Shuts down immediately after receiving one request

### `AppleClientSecretGenerator`
**Location:** same package

Generates the `client_secret` JWT required by Apple's token endpoint:
- Algorithm: ES256
- Claims: `iss` (team_id), `aud` ("https://appleid.apple.com"), `sub` (services_id), `iat`, `exp` (now + 5 min)
- Signs with the ES256 private key using `com.nimbusds:nimbus-jose-jwt`

> **Why nimbus-jose-jwt?** Java's `Signature.getInstance("SHA256withECDSA")` outputs DER-encoded signatures. JWT requires raw R+S format. Converting manually is a known footgun. nimbus-jose-jwt handles this correctly.

### DI Wiring
**File:** `composeApp/src/desktopMain/.../di/Modules.jvm.kt`

```kotlin
single<SynchronizationAuthenticationProvider>(named("sync-apple")) {
    JVMAppleAuthLayer(get(), get())
}
```

Add `get(named("sync-apple"))` to the list passed into `GenericALWrapperImpl`.

---

## Data Flow

```
initialize(canUseInteractiveFlow = true)
  ├─ DataStore: valid identity_token (exp > now)?
  │    └─ yes → commitState(SignedIn), return true
  ├─ DataStore: has refresh_token?
  │    └─ POST /auth/token with grant_type=refresh_token
  │         ├─ success → store new identity_token, commitState(SignedIn)
  │         └─ fail → fall through to interactive
  └─ Interactive:
       1. Start AppleCallbackServer on APPLE_CALLBACK_PORT
       2. Generate random state nonce
       3. Build auth URL → java.awt.Desktop.browse()
       4. Await CompletableDeferred (2 min timeout)
          User: browser → appleid.apple.com → relay → localhost:38472
       5. Verify state nonce
       6. AppleClientSecretGenerator.generate()
       7. POST https://appleid.apple.com/auth/token
       8. Decode identity_token JWT → extract sub, exp
       9. Store identity_token, userId, refresh_token in DataStore
      10. commitState(SignedIn)

signOut()
  → clear apple_auth_identity_token, apple_auth_user_id, apple_auth_refresh_token
  → commitState(SignedOut)
```

---

## Error Handling

| Scenario | Handling |
|---|---|
| 2-min timeout (user didn't complete auth) | Cancel deferred, stop server, `commitState(SignedOut)`, return false |
| Apple callback contains `error` param | Parse, stop server, return false |
| State nonce mismatch | Treat as security failure, return false |
| Token exchange non-200 | Log response, `commitState(SignedOut)`, return false |
| identity_token missing `sub` claim | Treat as auth failure, return false |
| Callback port in use | Retry on `APPLE_CALLBACK_PORT + 1`; if still fails, throw with clear message |
| Refresh token expired | Fall through to interactive flow |
| Build config missing (key not set) | Fail fast at `initialize()` with descriptive log |

---

## Dependencies

| Dependency | Purpose | Already in project? |
|---|---|---|
| `com.sun.net.httpserver` | Local callback HTTP server | Yes (JDK built-in) |
| `io.ktor:ktor-client-*` | Token exchange HTTP POST | Yes |
| `com.nimbusds:nimbus-jose-jwt` | ES256 JWT signing for client_secret | **No — add to desktopMain** |
| `java.awt.Desktop` | Open system browser | Yes (JDK built-in) |

---

## Testing

- **Unit tests** for `AppleClientSecretGenerator`: verify JWT structure, algorithm (`ES256`), required claims, 5-min expiry — no network calls needed.
- **Full flow** requires Apple Services ID + relay setup — manual smoke test only.
- No mocking of Apple endpoints or the HTTP server (consistent with existing test approach in this project).

---

## Out of Scope

- Cloud storage auth (only sync auth is in scope, matching the iOS implementation)
- Token revocation on sign-out (Apple endpoint exists but optional for desktop)
- Linux/Windows custom URL scheme registration
