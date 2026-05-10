# Apple ID Sign-In for JVM Desktop — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add `SyncAuthProvider.Apple` to the JVM desktop target via Apple's OAuth 2.0 web flow — browser opens Apple auth, a local HTTP server catches the callback via a domain relay, and the identity token is stored in DataStore matching the iOS implementation.

**Architecture:** A new `JVMAppleAuthLayer` extends `AuthLayerBase` and implements `SynchronizationAuthenticationProvider`, following the exact same pattern as `JVMMSALAuthLayer` / `JVMYALAuthLayer`. A helper object `JVMAppleClientSecretGenerator` generates the required ES256 client_secret JWT using `nimbus-jose-jwt`. Koin `getAll()` automatically picks up the new provider.

**Tech Stack:** Kotlin/JVM, `com.sun.net.httpserver.HttpServer` (JDK built-in), Ktor client (already in project), `com.nimbusds:nimbus-jose-jwt` (new), DataStore, BuildKonfig, Koin.

---

## Prerequisites (manual setup before coding)

These must be done in the Apple Developer portal before the feature can be tested:

1. **Register a Services ID** — Identifiers → + → Services IDs. Enable "Sign in with Apple". Example: `com.moneywallet.service`.
2. **Register a private key** — Keys → + → enable "Sign in with Apple". Download the `.p8` file. Note the Key ID.
3. **Configure redirect URI** — In the Services ID settings, add your domain under "Domains and Subdomains" and add `https://your-domain.com/apple-callback` as a Return URL.
4. **Deploy relay on your domain:**
   ```nginx
   location /apple-callback {
       return 302 http://localhost:38472$is_args$args;
   }
   ```
   This forwards Apple's auth code to the local callback server (preserving query params, stripping the path).
5. **Extract the private key** — open the `.p8` file, remove the `-----BEGIN PRIVATE KEY-----` and `-----END PRIVATE KEY-----` lines, join the remaining base64 lines into one continuous string (no spaces or newlines).

---

## File Structure

| Action | Path |
|---|---|
| **Create** | `composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleClientSecretGenerator.kt` |
| **Create** | `composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleAuthLayer.kt` |
| **Create** | `composeApp/src/desktopTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleClientSecretGeneratorTest.kt` |
| **Modify** | `gradle/libs.versions.toml` |
| **Modify** | `composeApp/build.gradle.kts` |
| **Modify** | `composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/di/Modules.jvm.kt` |

---

## Task 1: Add dependency + BuildConfig fields

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `composeApp/build.gradle.kts`

- [ ] **Step 1: Add nimbus-jose-jwt to version catalog**

In `gradle/libs.versions.toml`, in the `[versions]` section (alongside `msal4j`):
```toml
nimbus-jose-jwt = "9.48"
```

In the `[libraries]` section (alongside `msal4j`):
```toml
nimbus-jose-jwt = { module = "com.nimbusds:nimbus-jose-jwt", version.ref = "nimbus-jose-jwt" }
```

- [ ] **Step 2: Add dependency to desktopMain**

In `composeApp/build.gradle.kts`, inside `desktopMain.dependencies { ... }` (after the existing entries):
```kotlin
implementation(libs.nimbus.jose.jwt)
```

- [ ] **Step 3: Add Apple credentials to gradle.properties**

Add to your `gradle.properties` (this file is not committed to git):
```properties
APPLE_SERVICES_ID=com.your.service.id
APPLE_TEAM_ID=XXXXXXXXXX
APPLE_KEY_ID=XXXXXXXXXX
APPLE_PRIVATE_KEY=MIGHAgEAMBMGByqGSM49...your stripped base64 key...
APPLE_CALLBACK_PORT=38472
APPLE_RELAY_URL=https://your-domain.com/apple-callback
```

- [ ] **Step 4: Add Apple BuildConfig fields to build.gradle.kts**

In `composeApp/build.gradle.kts`, inside `buildkonfig { defaultConfigs { ... } }`, after the existing `buildConfigField` calls:
```kotlin
val appleServicesId = project.properties["APPLE_SERVICES_ID"] as? String ?: ""
val appleTeamId = project.properties["APPLE_TEAM_ID"] as? String ?: ""
val appleKeyId = project.properties["APPLE_KEY_ID"] as? String ?: ""
val applePrivateKey = project.properties["APPLE_PRIVATE_KEY"] as? String ?: ""
val appleRelayUrl = project.properties["APPLE_RELAY_URL"] as? String ?: ""

buildConfigField(FieldSpec.Type.STRING, "APPLE_SERVICES_ID", appleServicesId)
buildConfigField(FieldSpec.Type.STRING, "APPLE_TEAM_ID", appleTeamId)
buildConfigField(FieldSpec.Type.STRING, "APPLE_KEY_ID", appleKeyId)
buildConfigField(FieldSpec.Type.STRING, "APPLE_PRIVATE_KEY", applePrivateKey)
buildConfigField(FieldSpec.Type.STRING, "APPLE_RELAY_URL", appleRelayUrl)
buildConfigField(FieldSpec.Type.INT, "APPLE_CALLBACK_PORT", "38472")
```

- [ ] **Step 5: Sync Gradle and verify build compiles**

```bash
./gradlew :composeApp:compileKotlinDesktop
```

Expected: BUILD SUCCESSFUL (no errors).

- [ ] **Step 6: Commit**

```bash
git add gradle/libs.versions.toml composeApp/build.gradle.kts
git commit -m "feat: add nimbus-jose-jwt dependency and Apple BuildConfig fields for desktop"
```

---

## Task 2: JVMAppleClientSecretGenerator (TDD)

**Files:**
- Create: `composeApp/src/desktopTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleClientSecretGeneratorTest.kt`
- Create: `composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleClientSecretGenerator.kt`

- [ ] **Step 1: Create the test directory**

```bash
mkdir -p composeApp/src/desktopTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service
```

- [ ] **Step 2: Write the failing tests**

Create `composeApp/src/desktopTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleClientSecretGeneratorTest.kt`:

```kotlin
package ru.alexeystarchikov.moneywallet.synchronization.data.service

import com.nimbusds.jwt.SignedJWT
import java.security.KeyPairGenerator
import java.security.interfaces.ECPrivateKey
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JVMAppleClientSecretGeneratorTest {

    private fun generateTestKey(): String {
        val gen = KeyPairGenerator.getInstance("EC")
        gen.initialize(256)
        return Base64.getEncoder().encodeToString(gen.generateKeyPair().private.encoded)
    }

    @Test
    fun generatesES256Algorithm() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        assertEquals("ES256", jwt.header.algorithm.name)
    }

    @Test
    fun embedsKeyId() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        assertEquals("KEY1", jwt.header.keyID)
    }

    @Test
    fun embedsTeamIdAsIssuer() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("MYTEAM", "com.test", "KEY1", generateTestKey())
        )
        assertEquals("MYTEAM", jwt.jwtClaimsSet.issuer)
    }

    @Test
    fun embedsServicesIdAsSubject() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.my.service", "KEY1", generateTestKey())
        )
        assertEquals("com.my.service", jwt.jwtClaimsSet.subject)
    }

    @Test
    fun setsAppleAudience() {
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        assertTrue(jwt.jwtClaimsSet.audience.contains("https://appleid.apple.com"))
    }

    @Test
    fun expiresInApproximatelyFiveMinutes() {
        val before = System.currentTimeMillis()
        val jwt = SignedJWT.parse(
            JVMAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        val expiryMs = jwt.jwtClaimsSet.expirationTime.time
        val expectedExpiry = before + 5 * 60 * 1000L
        assertTrue(expiryMs in (expectedExpiry - 2000)..(expectedExpiry + 2000))
    }
}
```

- [ ] **Step 3: Run and verify tests fail**

```bash
./gradlew :composeApp:desktopTest --tests "*.JVMAppleClientSecretGeneratorTest"
```

Expected: FAIL with `Unresolved reference: JVMAppleClientSecretGenerator`.

- [ ] **Step 4: Write the implementation**

Create `composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleClientSecretGenerator.kt`:

```kotlin
package ru.alexeystarchikov.moneywallet.synchronization.data.service

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.ECDSASigner
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import java.security.KeyFactory
import java.security.interfaces.ECPrivateKey
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import java.util.Date

object JVMAppleClientSecretGenerator {

    fun generate(teamId: String, servicesId: String, keyId: String, privateKeyBase64: String): String {
        val keyBytes = Base64.getDecoder().decode(privateKeyBase64)
        val privateKey = KeyFactory.getInstance("EC")
            .generatePrivate(PKCS8EncodedKeySpec(keyBytes)) as ECPrivateKey

        val now = System.currentTimeMillis()
        val header = JWSHeader.Builder(JWSAlgorithm.ES256).keyID(keyId).build()
        val claims = JWTClaimsSet.Builder()
            .issuer(teamId)
            .subject(servicesId)
            .audience("https://appleid.apple.com")
            .issueTime(Date(now))
            .expirationTime(Date(now + 5 * 60 * 1000L))
            .build()

        val jwt = SignedJWT(header, claims)
        jwt.sign(ECDSASigner(privateKey))
        return jwt.serialize()
    }
}
```

- [ ] **Step 5: Run and verify tests pass**

```bash
./gradlew :composeApp:desktopTest --tests "*.JVMAppleClientSecretGeneratorTest"
```

Expected: BUILD SUCCESSFUL, all 6 tests pass.

- [ ] **Step 6: Commit**

```bash
git add composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleClientSecretGenerator.kt \
        composeApp/src/desktopTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleClientSecretGeneratorTest.kt
git commit -m "feat: add JVMAppleClientSecretGenerator with ES256 JWT signing"
```

---

## Task 3: JVMAppleAuthLayer

**Files:**
- Create: `composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleAuthLayer.kt`

- [ ] **Step 1: Create JVMAppleAuthLayer.kt**

```kotlin
package ru.alexeystarchikov.moneywallet.synchronization.data.service

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import me.kosert.flowbus.GlobalBus
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider
import java.awt.Desktop
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.util.UUID
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Instant

@OptIn(ExperimentalEncodingApi::class)
class JVMAppleAuthLayer(
    timeService: TimeService,
    dataStoreFactory: DataStoreFactory,
    private val client: HttpClient,
    private val crashLogger: CrashLogger
) : AuthLayerBase("sync-apple", emptyArray(), timeService), SynchronizationAuthenticationProvider {

    private val port = BuildKonfig.APPLE_CALLBACK_PORT
    private val servicesId = BuildKonfig.APPLE_SERVICES_ID
    private val teamId = BuildKonfig.APPLE_TEAM_ID
    private val keyId = BuildKonfig.APPLE_KEY_ID
    private val privateKey = BuildKonfig.APPLE_PRIVATE_KEY
    private val relayUrl = BuildKonfig.APPLE_RELAY_URL

    private var identityToken: String? = null
    private var storedUserId: String? = null
    private val _preferences = dataStoreFactory.create("apple_auth")

    override val syncProvider: SyncAuthProvider get() = SyncAuthProvider.Apple
    override val authHeader: String get() = identityToken?.let { "Bearer $it" } ?: ""
    override val userId: String get() = storedUserId ?: ""

    @Serializable
    private data class AppleTokenResponse(
        @SerialName("access_token") val accessToken: String? = null,
        @SerialName("refresh_token") val refreshToken: String? = null,
        @SerialName("id_token") val identityToken: String? = null,
        @SerialName("error") val error: String? = null
    )

    override suspend fun doSignin(canUseInteractiveFlow: Boolean) {
        if (identityToken != null) {
            updateState(AuthState.GettingTokenSilently)
            commitState(AuthState.SignedIn)
            return
        }

        val savedRefresh = _preferences.data.map { it[REFRESH_TOKEN] ?: "" }.first()
        if (savedRefresh.isNotEmpty()) {
            updateState(AuthState.GettingTokenSilently)
            if (tryRefresh(savedRefresh)) return
        }

        if (!canUseInteractiveFlow) {
            updateState(AuthState.NeedToSignIn)
            return
        }

        updateState(AuthState.SigningIn)
        runInteractiveFlow()
    }

    override suspend fun doSignin() = doSignin(false)

    private suspend fun runInteractiveFlow() {
        val stateNonce = UUID.randomUUID().toString()
        val deferred = CompletableDeferred<Map<String, String>>()

        val server = try {
            buildCallbackServer(deferred)
        } catch (ex: java.net.BindException) {
            Log.e(TAG, "Cannot bind to port $port: ${ex.message}")
            GlobalBus.post(ShowSnackbarMessageEvent("Apple sign-in failed: port $port is already in use"))
            resetState()
            return
        }
        server.start()

        try {
            val authUrl = "https://appleid.apple.com/auth/authorize" +
                "?client_id=$servicesId" +
                "&redirect_uri=${UrlEncoderUtil.encode(relayUrl)}" +
                "&response_type=code" +
                    "&scope=" +
                "&response_mode=query" +
                "&state=$stateNonce"
            withContext(Dispatchers.IO) { Desktop.getDesktop().browse(URI(authUrl)) }

            val params = withTimeoutOrNull(120_000L) { deferred.await() }
            if (params == null) {
                Log.w(TAG, "Apple auth timed out after 2 minutes")
                resetState()
                return
            }

            val error = params["error"]
            if (error != null) {
                Log.w(TAG, "Apple returned error: $error")
                resetState()
                return
            }

            val code = params["code"]
            if (code.isNullOrEmpty()) {
                Log.w(TAG, "No code in Apple callback params")
                resetState()
                return
            }

            if (params["state"] != stateNonce) {
                Log.e(TAG, "Apple auth state nonce mismatch — possible CSRF")
                resetState()
                return
            }

            exchangeCode(code)
        } finally {
            server.stop(0)
        }
    }

    private fun buildCallbackServer(deferred: CompletableDeferred<Map<String, String>>): HttpServer {
        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0)
        server.createContext("/") { exchange ->
            val params = parseQueryParams(exchange.requestURI.query ?: "")
            val html = SUCCESS_HTML.toByteArray()
            exchange.responseHeaders["Content-Type"] = listOf("text/html; charset=UTF-8")
            exchange.sendResponseHeaders(200, html.size.toLong())
            exchange.responseBody.use { it.write(html) }
            deferred.complete(params)
        }
        return server
    }

    private suspend fun exchangeCode(code: String) {
        val clientSecret = JVMAppleClientSecretGenerator.generate(teamId, servicesId, keyId, privateKey)
        val response = client.post("https://appleid.apple.com/auth/token") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                "grant_type=authorization_code" +
                "&client_id=${UrlEncoderUtil.encode(servicesId)}" +
                "&client_secret=${UrlEncoderUtil.encode(clientSecret)}" +
                "&code=${UrlEncoderUtil.encode(code)}" +
                "&redirect_uri=${UrlEncoderUtil.encode(relayUrl)}"
            )
        }
        if (!response.status.isSuccess()) {
            Log.e(TAG, "Token exchange failed: ${response.status} ${response.bodyAsText()}")
            resetState()
            return
        }
        handleTokenResponse(response.body<AppleTokenResponse>())
    }

    private suspend fun tryRefresh(refreshToken: String): Boolean {
        val clientSecret = JVMAppleClientSecretGenerator.generate(teamId, servicesId, keyId, privateKey)
        val response = client.post("https://appleid.apple.com/auth/token") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                "grant_type=refresh_token" +
                "&client_id=${UrlEncoderUtil.encode(servicesId)}" +
                "&client_secret=${UrlEncoderUtil.encode(clientSecret)}" +
                "&refresh_token=${UrlEncoderUtil.encode(refreshToken)}"
            )
        }
        if (!response.status.isSuccess()) return false
        val tokenResponse = response.body<AppleTokenResponse>()
        if (tokenResponse.error != null || tokenResponse.identityToken == null) return false
        handleTokenResponse(tokenResponse)
        return currentState == AuthState.SignedIn
    }

    private suspend fun handleTokenResponse(tokenResponse: AppleTokenResponse) {
        if (tokenResponse.error != null) {
            Log.e(TAG, "Apple token error: ${tokenResponse.error}")
            resetState()
            return
        }
        val idToken = tokenResponse.identityToken ?: run {
            Log.e(TAG, "No id_token in Apple response")
            resetState()
            return
        }
        val sub = parseJwtClaim(idToken, "sub") ?: run {
            Log.e(TAG, "No sub claim in Apple id_token")
            resetState()
            return
        }
        identityToken = idToken
        storedUserId = sub
        saveCredentials(idToken, sub, tokenResponse.refreshToken)
        commitState(AuthState.SignedIn)
    }

    override suspend fun getTokenExpiration(): LocalDateTime? {
        val token = identityToken ?: run {
            val saved = _preferences.data.map { it[IDENTITY_TOKEN] ?: "" }.first()
            if (saved.isBlank()) return null
            identityToken = saved
            storedUserId = _preferences.data.map { it[USER_ID] ?: "" }.first().ifBlank { null }
            saved
        }
        return parseJwtExpiration(token)
    }

    override suspend fun onTokenExpired() {
        identityToken = null
        storedUserId = null
        _preferences.edit { it.clear() }
    }

    override fun signOut(): Flow<Boolean> = flow {
        updateState(AuthState.SigningOut)
        onTokenExpired()
        commitState(AuthState.SignedOut)
        emit(true)
    }

    private suspend fun saveCredentials(token: String, userId: String, refreshToken: String?) {
        _preferences.edit {
            it[IDENTITY_TOKEN] = token
            it[USER_ID] = userId
            if (refreshToken != null) it[REFRESH_TOKEN] = refreshToken
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split('&').associate { pair ->
            val idx = pair.indexOf('=')
            if (idx < 0) pair to "" else pair.substring(0, idx) to pair.substring(idx + 1)
        }
    }

    private fun parseJwtClaim(token: String, claim: String): String? = try {
        val parts = token.split('.')
        if (parts.size < 2) null
        else {
            val decoded = Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[1])
            val obj = Json.decodeFromString<JsonObject>(decoded.decodeToString())
            obj[claim]?.toString()?.trim('"')
        }
    } catch (ex: Throwable) {
        crashLogger.logError(ex, "JVMAppleAuthLayer.parseJwtClaim")
        null
    }

    private fun parseJwtExpiration(token: String): LocalDateTime? = try {
        val parts = token.split('.')
        if (parts.size < 2) null
        else {
            val decoded = Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[1])
            val obj = Json.decodeFromString<JsonObject>(decoded.decodeToString())
            val exp = obj["exp"]?.toString()?.toLongOrNull() ?: return null
            Instant.fromEpochSeconds(exp).toLocalDateTime(TimeZone.currentSystemDefault())
        }
    } catch (ex: Throwable) {
        crashLogger.logError(ex, "JVMAppleAuthLayer.parseJwtExpiration")
        null
    }

    private companion object {
        const val TAG = "JVMAppleAuthLayer"
        const val SUCCESS_HTML =
            "<html><head><title>Done</title></head><body>" +
            "Authentication complete. You can close this tab and return to the app." +
            "</body></html>"
        val USER_ID = stringPreferencesKey("apple_auth_user_id")
        val IDENTITY_TOKEN = stringPreferencesKey("apple_auth_identity_token")
        val REFRESH_TOKEN = stringPreferencesKey("apple_auth_refresh_token")
    }
}
```

- [ ] **Step 2: Verify it compiles**

```bash
./gradlew :composeApp:compileKotlinDesktop
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/JVMAppleAuthLayer.kt
git commit -m "feat: add JVMAppleAuthLayer for Apple ID sign-in on JVM desktop"
```

---

## Task 4: Wire DI

**Files:**
- Modify: `composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/di/Modules.jvm.kt`

- [ ] **Step 1: Add import**

In `Modules.jvm.kt`, add to the existing imports block:
```kotlin
import ru.alexeystarchikov.moneywallet.synchronization.data.service.JVMAppleAuthLayer
```

- [ ] **Step 2: Register the provider**

In `Modules.jvm.kt`, inside `actual val synchronizationModule = module { ... }`, after the `sync-yal` block (before the `GenericSync` block):
```kotlin
single<SynchronizationAuthenticationProvider>(named("sync-apple")) {
    JVMAppleAuthLayer(
        timeService = get(),
        dataStoreFactory = get(),
        client = get(),
        crashLogger = get()
    )
}
```

No change to the `GenericSync` block — `getAll()` automatically picks up the new provider.

- [ ] **Step 3: Verify it compiles**

```bash
./gradlew :composeApp:compileKotlinDesktop
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Run all desktop tests**

```bash
./gradlew :composeApp:desktopTest
```

Expected: BUILD SUCCESSFUL, all tests pass.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/desktopMain/kotlin/ru/alexeystarchikov/moneywallet/di/Modules.jvm.kt
git commit -m "feat: register JVMAppleAuthLayer in Koin DI for desktop sync"
```

---

## Task 5: Smoke test checklist

After completing Tasks 1–4 and the Apple Developer prerequisites:

- [ ] Run the desktop app: `./gradlew :composeApp:runDesktop`
- [ ] Navigate to sync settings and select "Apple" as the authentication provider
- [ ] Trigger sign-in — browser should open to Apple's login page
- [ ] Complete Apple sign-in — browser should redirect to your relay domain, then to localhost, and show "Authentication complete"
- [ ] Verify the desktop app transitions to `SignedIn` state and sync works
- [ ] Sign out — verify the app transitions to `SignedOut` and clears credentials
- [ ] Restart the app — verify silent token restore (loads from DataStore without opening browser)
- [ ] Wait for token expiry or clear DataStore — verify silent refresh with refresh_token works

> **Note:** If the provider selection UI on desktop does not currently list Apple as an option, the provider is wired but unreachable. Check the sync settings screen composable that renders the provider list and add `SyncAuthProvider.Apple` to the desktop-visible options.
