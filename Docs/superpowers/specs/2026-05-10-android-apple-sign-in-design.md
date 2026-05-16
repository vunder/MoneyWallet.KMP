# Android Apple Sign-In Design

**Date:** 2026-05-10
**Branch:** feature/android-apple-sign-in
**Status:** Ready for implementation

## Overview

Add Apple Sign-In (Sign In with Apple) to the Android platform, enabling users who already use Apple sync on iOS or Desktop to authenticate on Android. The implementation follows the existing YAL (Yandex) and JVM Apple patterns already present in the codebase.

## Context

| Platform | Mechanism |
|---|---|
| iOS | Native `ASAuthorization` framework — no private key needed |
| Desktop (JVM) | OAuth2 via local HTTP callback server + relay URL; `JVMAppleClientSecretGenerator` signs the `client_secret` JWT |
| Android (new) | OAuth2 via browser Intent + `apple-auth://` custom URI scheme callback; same `JVMAppleClientSecretGenerator` |

Apple does not provide a native Android SDK for Sign In with Apple. The web OAuth2 flow is the official approach for non-Apple platforms.

## Architecture

```
User taps "Sign in with Apple"
         │
         ▼
AndroidAppleAuthLayer.doSignin(canUseInteractiveFlow=true)
  • generates stateParam = "$nonce|android"
  • stores stateParam for CSRF validation
  • subscribes EventsReceiver to AppleCallbackEvent (GlobalBus)
  • fires Intent(ACTION_VIEW) → browser opens Apple auth URL
    redirect_uri = APPLE_RELAY_URL (same as desktop)
    state        = "$nonce|android"
         │
         ▼  (user authenticates in browser)
         │
Apple redirects → relay server
  relay reads state, sees "|android" suffix
  relay redirects → apple-auth://apple-callback?code=CODE&state=STATE
         │
         ▼
Android OS routes URI to SignInHandlerActivity
  (intent-filter: scheme=apple-auth, host=apple-callback)
  extracts code + state
  posts AppleCallbackEvent(code, state) to GlobalBus (retain=false)
  finish()
         │
         ▼
AndroidAppleAuthLayer receives AppleCallbackEvent
  validates state == stateParam (CSRF check)
  calls JVMAppleClientSecretGenerator.generate(teamId, servicesId, keyId, privateKey)
  POSTs code to https://appleid.apple.com/auth/token via Ktor HttpClient
  parses id_token (JWT) + refresh_token from response
  stores both in DataStore ("apple_auth")
  commitState(AuthState.SignedIn)
         │
         ▼  (subsequent app launches — no interactive flow)
AndroidAppleAuthLayer.doSignin(canUseInteractiveFlow=false)
  1. in-memory identityToken present → GettingTokenSilently → SignedIn
  2. stored refreshToken found → tryRefresh() → SignedIn
  3. neither → NeedToSignIn
```

## New File

### `composeApp/src/androidMain/.../synchronization/data/service/AndroidAppleAuthLayer.kt`

```
class AndroidAppleAuthLayer(
    timeService: TimeService,
    dataStoreFactory: DataStoreFactory,
    context: Context,
    client: HttpClient,
    crashLogger: CrashLogger
) : AuthLayerBase("sync-apple", emptyArray(), timeService),
    SynchronizationAuthenticationProvider
```

**State fields:**
- `identityToken: String?` — in-memory JWT
- `storedUserId: String?` — `sub` claim from id_token
- `pendingStateParam: String?` — stored during interactive flow for CSRF validation
- `_receiver: EventsReceiver?` — strong ref, prevents GC before callback fires
- `_preferences` — DataStore(`"apple_auth"`) — same namespace as iOS/desktop (credentials not shared across platforms; namespace is for consistency)

**DataStore keys:** `apple_auth_identity_token`, `apple_auth_user_id`, `apple_auth_refresh_token`

**`doSignin(canUseInteractiveFlow: Boolean)`:**
1. In-memory `identityToken` present → `GettingTokenSilently` → `SignedIn`
2. Load `REFRESH_TOKEN` from DataStore → `tryRefresh()` → `SignedIn` if successful
3. `!canUseInteractiveFlow` → `NeedToSignIn`
4. Generate `stateParam = "$nonce|android"`, store in field, subscribe `EventsReceiver`, fire `Intent(ACTION_VIEW)` with Apple auth URL

**`doSignin()`** (no-arg, background-only): same as above but stops at step 3.

**`exchangeCode(code)`:** calls `JVMAppleClientSecretGenerator.generate(...)`, POSTs to `https://appleid.apple.com/auth/token`, calls `handleTokenResponse()`.

**`tryRefresh(refreshToken)`:** same POST with `grant_type=refresh_token`.

**`handleTokenResponse()`:** parses `id_token` JWT, extracts `sub` claim, saves to DataStore, `commitState(SignedIn)`.

**`getTokenExpiration()`:** decodes JWT `exp` claim from `identityToken` (loads from DataStore if in-memory is null).

**`onTokenExpired()`:** clears in-memory fields + DataStore.

**`signOut()`:** `SigningOut` → `onTokenExpired()` → `SignedOut`, emits `true`.

**`AppleCallbackEvent`:** `data class AppleCallbackEvent(val code: String, val state: String)` — defined in same file (mirrors `YALEvent` pattern).

## Modified Files

### `composeApp/src/androidMain/.../SignInHandlerActivity.kt`

Add branch in `processUri()`:

```kotlin
if (uri.scheme == "apple-auth" && uri.host == "apple-callback") {
    val code = uri.getQueryParameter("code") ?: ""
    val state = uri.getQueryParameter("state") ?: ""
    GlobalBus.post(AppleCallbackEvent(code, state), retain = false)
    finish()
}
```

### `androidApp/src/main/AndroidManifest.xml`

Add intent filter to `SignInHandlerActivity`:

```xml
<intent-filter>
    <action android:name="android.intent.action.VIEW" />
    <category android:name="android.intent.category.DEFAULT" />
    <category android:name="android.intent.category.BROWSABLE" />
    <data android:scheme="apple-auth" android:host="apple-callback" />
</intent-filter>
```

### `composeApp/src/androidMain/.../di/Modules.android.kt`

Add to `synchronizationModule`:

```kotlin
single<SynchronizationAuthenticationProvider>(named("sync-apple")) {
    AndroidAppleAuthLayer(
        timeService = get(),
        dataStoreFactory = get(),
        context = get(),
        client = get(),
        crashLogger = get()
    )
}
```

`GenericALWrapperImpl` uses `getAll<SynchronizationAuthenticationProvider>()` — picks up the new provider automatically, no further wiring needed.

## BuildKonfig

No new keys required. The following keys already exist from the desktop implementation and are accessible from `androidMain`:

- `APPLE_SERVICES_ID`
- `APPLE_TEAM_ID`
- `APPLE_KEY_ID`
- `APPLE_PRIVATE_KEY`
- `APPLE_RELAY_URL`

## Relay Server Contract (server-side requirement)

The relay server must be updated to support Android redirects:

| State param format | Platform | Relay action |
|---|---|---|
| Plain UUID (no `\|`) | Desktop | Redirect to `http://localhost:PORT?code=CODE&state=STATE` (existing) |
| `"$uuid\|android"` | Android | Redirect to `apple-auth://apple-callback?code=CODE&state=STATE` (new) |

No changes to the registered Apple redirect URI — the same `APPLE_RELAY_URL` is used for both platforms.

## Error Handling

| Scenario | Handling |
|---|---|
| State nonce mismatch | Log CSRF warning → `resetState()` |
| Empty `code` in callback | Log → `resetState()` |
| Token exchange HTTP error | Log status + body → `resetState()` |
| Refresh token expired/invalid | `resetState()` → `NeedToSignIn` on next `doSignin` call |
| `EventsReceiver` never fires (user closes browser) | Receiver stays subscribed; next `doSignin(true)` call creates a new one |
| App killed while browser open (edge case) | Event lost on relaunch; user retries sign-in |

## Dependencies

No new dependencies. `nimbus-jose-jwt` (`com.nimbusds:nimbus-jose-jwt`) is already declared in `composeApp/build.gradle.kts` and used by `JVMAppleClientSecretGenerator`.
