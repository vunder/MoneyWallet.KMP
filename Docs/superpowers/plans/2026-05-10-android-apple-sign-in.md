# Android Apple Sign-In Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add Apple Sign-In to Android by implementing an OAuth2 browser-based flow that mirrors the existing YAL pattern and desktop Apple layer.

**Architecture:** `AndroidAppleAuthLayer` (in `androidMain`) opens a browser intent to Apple's auth URL with `state="$nonce|android"`. The relay server redirects to `apple-auth://apple-callback`, which `SignInHandlerActivity` catches and posts as `AppleCallbackEvent` to `GlobalBus`. The layer subscribes to this event, exchanges the code for tokens using `AndroidAppleClientSecretGenerator` (ES256 JWT signed secret), and stores the id\_token + refresh\_token in DataStore.

**Tech Stack:** Kotlin Multiplatform (`androidMain`), Ktor HttpClient, `me.kosert.flowbus` (GlobalBus/EventsReceiver), DataStore Preferences, `com.nimbusds:nimbus-jose-jwt`, `net.thauvin.erik.urlencoder`

---

## File Map

| Action | Path |
|--------|------|
| Create | `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleClientSecretGenerator.kt` |
| Create | `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleAuthLayer.kt` |
| Create (test) | `composeApp/src/androidUnitTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleClientSecretGeneratorTest.kt` |
| Create (test) | `composeApp/src/androidUnitTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AppleJwtHelpersTest.kt` |
| Modify | `composeApp/build.gradle.kts` — add `nimbus-jose-jwt` to `androidMain` |
| Modify | `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/SignInHandlerActivity.kt` |
| Modify | `androidApp/src/main/AndroidManifest.xml` |
| Modify | `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/di/Modules.android.kt` |

---

## Task 1: Add nimbus-jose-jwt to androidMain build config

**Files:**
- Modify: `composeApp/build.gradle.kts`

- [ ] **Step 1: Add dependency**

In `composeApp/build.gradle.kts`, inside the `androidMain.dependencies { ... }` block, add after the existing Ktor line:

```kotlin
implementation(libs.nimbus.jose.jwt)
```

The block looks like this after the change:

```kotlin
androidMain.dependencies {
    // ... existing deps ...
    // Ktor
    implementation(libs.ktor.client.okhttp)

    implementation(libs.nimbus.jose.jwt)   // <-- add this line

    implementation(libs.androidx.compose.material3.adaptive.navigation)
    // ...
}
```

- [ ] **Step 2: Sync and verify build**

```bash
./gradlew :composeApp:assembleGoogleDebug
```

Expected: BUILD SUCCESSFUL (no new errors)

- [ ] **Step 3: Commit**

```bash
git add composeApp/build.gradle.kts
git commit -m "build: add nimbus-jose-jwt to androidMain for Apple sign-in"
```

---

## Task 2: AndroidAppleClientSecretGenerator + tests

`JVMAppleClientSecretGenerator` lives in `desktopMain` and is not accessible from `androidMain`. This task creates an identical implementation in `androidMain`.

**Files:**
- Create: `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleClientSecretGenerator.kt`
- Create (test): `composeApp/src/androidUnitTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleClientSecretGeneratorTest.kt`

- [ ] **Step 1: Create test directory structure**

```bash
mkdir -p composeApp/src/androidUnitTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service
```

- [ ] **Step 2: Write the failing test**

Create `composeApp/src/androidUnitTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleClientSecretGeneratorTest.kt`:

```kotlin
package ru.alexeystarchikov.moneywallet.synchronization.data.service

import com.nimbusds.jwt.SignedJWT
import java.security.KeyPairGenerator
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AndroidAppleClientSecretGeneratorTest {

    private fun generateTestKey(): String {
        val gen = KeyPairGenerator.getInstance("EC")
        gen.initialize(256)
        return Base64.getEncoder().encodeToString(gen.generateKeyPair().private.encoded)
    }

    @Test
    fun generatesES256Algorithm() {
        val jwt = SignedJWT.parse(
            AndroidAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        assertEquals("ES256", jwt.header.algorithm.name)
    }

    @Test
    fun embedsKeyId() {
        val jwt = SignedJWT.parse(
            AndroidAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        assertEquals("KEY1", jwt.header.keyID)
    }

    @Test
    fun embedsTeamIdAsIssuer() {
        val jwt = SignedJWT.parse(
            AndroidAppleClientSecretGenerator.generate("MYTEAM", "com.test", "KEY1", generateTestKey())
        )
        assertEquals("MYTEAM", jwt.jwtClaimsSet.issuer)
    }

    @Test
    fun embedsServicesIdAsSubject() {
        val jwt = SignedJWT.parse(
            AndroidAppleClientSecretGenerator.generate("TEAM", "com.my.service", "KEY1", generateTestKey())
        )
        assertEquals("com.my.service", jwt.jwtClaimsSet.subject)
    }

    @Test
    fun setsAppleAudience() {
        val jwt = SignedJWT.parse(
            AndroidAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        assertTrue(jwt.jwtClaimsSet.audience.contains("https://appleid.apple.com"))
    }

    @Test
    fun expiresInApproximatelyFiveMinutes() {
        val before = System.currentTimeMillis()
        val jwt = SignedJWT.parse(
            AndroidAppleClientSecretGenerator.generate("TEAM", "com.test", "KEY1", generateTestKey())
        )
        val expiryMs = jwt.jwtClaimsSet.expirationTime.time
        val expectedExpiry = before + 5 * 60 * 1000L
        assertTrue(expiryMs in (expectedExpiry - 2000)..(expectedExpiry + 2000))
    }
}
```

- [ ] **Step 3: Run test — expect FAIL**

```bash
./gradlew :composeApp:testDebugUnitTest --tests "*.AndroidAppleClientSecretGeneratorTest"
```

Expected: compilation error — `AndroidAppleClientSecretGenerator` does not exist yet.

- [ ] **Step 4: Create the implementation**

Create `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleClientSecretGenerator.kt`:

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

object AndroidAppleClientSecretGenerator {

    fun generate(teamId: String, servicesId: String, keyId: String, privateKeyBase64: String): String {
        val privateKey = try {
            val keyBytes = Base64.getDecoder().decode(privateKeyBase64)
            KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(keyBytes)) as ECPrivateKey
        } catch (ex: Exception) {
            throw IllegalArgumentException("Invalid Apple private key configuration: ${ex.message}", ex)
        }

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

- [ ] **Step 5: Run tests — expect PASS**

```bash
./gradlew :composeApp:testDebugUnitTest --tests "*.AndroidAppleClientSecretGeneratorTest"
```

Expected: 6 tests pass, 0 failures.

- [ ] **Step 6: Commit**

```bash
git add composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleClientSecretGenerator.kt \
        composeApp/src/androidUnitTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleClientSecretGeneratorTest.kt
git commit -m "feat: add AndroidAppleClientSecretGenerator with ES256 JWT signing"
```

---

## Task 3: JWT parsing helpers + tests

These two package-level functions are extracted for testability and used by `AndroidAppleAuthLayer` in Task 4.

**Files:**
- Create (test): `composeApp/src/androidUnitTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AppleJwtHelpersTest.kt`
- Create: `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleAuthLayer.kt` (partial — helpers only, class stub)

- [ ] **Step 1: Write the failing test**

Create `composeApp/src/androidUnitTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AppleJwtHelpersTest.kt`:

```kotlin
package ru.alexeystarchikov.moneywallet.synchronization.data.service

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalEncodingApi::class)
class AppleJwtHelpersTest {

    private fun buildFakeToken(sub: String, exp: Long): String {
        val payload = """{"sub":"$sub","iss":"https://appleid.apple.com","aud":"com.test","exp":$exp}"""
        val encoded = Base64.encode(payload.encodeToByteArray())
        return "fakehdr.$encoded.fakesig"
    }

    @Test
    fun parseAppleJwtClaim_returnsSub() {
        val token = buildFakeToken("user123", 9999999999L)
        assertEquals("user123", parseAppleJwtClaim(token, "sub"))
    }

    @Test
    fun parseAppleJwtClaim_returnsIssuer() {
        val token = buildFakeToken("user123", 9999999999L)
        assertEquals("https://appleid.apple.com", parseAppleJwtClaim(token, "iss"))
    }

    @Test
    fun parseAppleJwtClaim_returnsNullForMissingClaim() {
        val token = buildFakeToken("user123", 9999999999L)
        assertNull(parseAppleJwtClaim(token, "nonexistent"))
    }

    @Test
    fun parseAppleJwtClaim_returnsNullForMalformedToken() {
        assertNull(parseAppleJwtClaim("not.a.valid.jwt.at.all.with.too.many.parts", "sub"))
    }

    @Test
    fun parseAppleJwtClaim_returnsNullForEmptyToken() {
        assertNull(parseAppleJwtClaim("", "sub"))
    }

    @Test
    fun parseAppleJwtExpiration_returnsExpiration() {
        val expSeconds = 2000000000L
        val token = buildFakeToken("user123", expSeconds)
        val result = parseAppleJwtExpiration(token)
        // Convert back to epoch seconds using the same timezone the implementation uses,
        // avoiding any dependency on which timezone the test machine is in.
        val resultEpochSeconds = result
            ?.toInstant(kotlinx.datetime.TimeZone.currentSystemDefault())
            ?.epochSeconds
        assertEquals(expSeconds, resultEpochSeconds)
    }

    @Test
    fun parseAppleJwtExpiration_returnsNullForMissingExp() {
        val payload = """{"sub":"user123","iss":"https://appleid.apple.com"}"""
        val encoded = Base64.encode(payload.encodeToByteArray())
        val token = "fakehdr.$encoded.fakesig"
        assertNull(parseAppleJwtExpiration(token))
    }

    @Test
    fun parseAppleJwtExpiration_returnsNullForMalformedToken() {
        assertNull(parseAppleJwtExpiration("onlyonepart"))
    }
}
```

- [ ] **Step 2: Run test — expect FAIL**

```bash
./gradlew :composeApp:testDebugUnitTest --tests "*.AppleJwtHelpersTest"
```

Expected: compilation error — `parseAppleJwtClaim` and `parseAppleJwtExpiration` do not exist yet.

- [ ] **Step 3: Create AndroidAppleAuthLayer.kt with helpers and a compile stub**

Create `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleAuthLayer.kt`:

```kotlin
package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.subscribe
import net.thauvin.erik.urlencoder.UrlEncoderUtil
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider
import java.util.UUID
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Instant

data class AppleCallbackEvent(val code: String, val state: String)

@OptIn(ExperimentalEncodingApi::class)
class AndroidAppleAuthLayer(
    timeService: TimeService,
    dataStoreFactory: DataStoreFactory,
    private val context: Context,
    private val client: HttpClient,
    private val crashLogger: CrashLogger
) : AuthLayerBase("sync-apple", emptyArray(), timeService),
    SynchronizationAuthenticationProvider {

    private var identityToken: String? = null
    private var storedUserId: String? = null
    private var pendingStateParam: String? = null
    private var _receiver: EventsReceiver? = null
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
        updateState(AuthState.SigningIn)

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
        val stateNonce = UUID.randomUUID().toString()
        pendingStateParam = "$stateNonce|android"

        _receiver = EventsReceiver()
        _receiver?.subscribe<AppleCallbackEvent> { event ->
            _receiver?.unsubscribe()
            _receiver = null
            if (event.state != pendingStateParam) {
                Log.e(TAG, "Apple auth state nonce mismatch — possible CSRF")
                resetState()
                return@subscribe
            }
            if (event.code.isEmpty()) {
                Log.w(TAG, "Empty code in Apple callback")
                resetState()
                return@subscribe
            }
            CoroutineScope(Dispatchers.IO).launch {
                exchangeCode(event.code)
            }
        }

        val authUrl = "https://appleid.apple.com/auth/authorize" +
            "?client_id=${UrlEncoderUtil.encode(BuildKonfig.APPLE_SERVICES_ID)}" +
            "&redirect_uri=${UrlEncoderUtil.encode(BuildKonfig.APPLE_RELAY_URL)}" +
            "&response_type=code" +
            "&scope" +
            "&response_mode=query" +
            "&state=${UrlEncoderUtil.encode(pendingStateParam!!)}"

        val browserIntent = Intent(Intent.ACTION_VIEW, authUrl.toUri())
            .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(browserIntent)
    }

    override suspend fun doSignin() = doSignin(false)

    private suspend fun exchangeCode(code: String) {
        val clientSecret = AndroidAppleClientSecretGenerator.generate(
            BuildKonfig.APPLE_TEAM_ID,
            BuildKonfig.APPLE_SERVICES_ID,
            BuildKonfig.APPLE_KEY_ID,
            BuildKonfig.APPLE_PRIVATE_KEY
        )
        val response = client.post("https://appleid.apple.com/auth/token") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                "grant_type=authorization_code" +
                    "&client_id=${UrlEncoderUtil.encode(BuildKonfig.APPLE_SERVICES_ID)}" +
                    "&client_secret=${UrlEncoderUtil.encode(clientSecret)}" +
                    "&code=${UrlEncoderUtil.encode(code)}" +
                    "&redirect_uri=${UrlEncoderUtil.encode(BuildKonfig.APPLE_RELAY_URL)}"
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
        val clientSecret = AndroidAppleClientSecretGenerator.generate(
            BuildKonfig.APPLE_TEAM_ID,
            BuildKonfig.APPLE_SERVICES_ID,
            BuildKonfig.APPLE_KEY_ID,
            BuildKonfig.APPLE_PRIVATE_KEY
        )
        val response = client.post("https://appleid.apple.com/auth/token") {
            contentType(ContentType.Application.FormUrlEncoded)
            setBody(
                "grant_type=refresh_token" +
                    "&client_id=${UrlEncoderUtil.encode(BuildKonfig.APPLE_SERVICES_ID)}" +
                    "&client_secret=${UrlEncoderUtil.encode(clientSecret)}" +
                    "&refresh_token=${UrlEncoderUtil.encode(refreshToken)}"
            )
        }
        if (!response.status.isSuccess()) {
            Log.e(TAG, "Token refresh failed: ${response.status} ${response.bodyAsText()}")
            resetState()
            return false
        }
        handleTokenResponse(response.body<AppleTokenResponse>())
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
        val sub = parseAppleJwtClaim(idToken, "sub") ?: run {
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
        return parseAppleJwtExpiration(token)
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

    private companion object {
        const val TAG = "AndroidAppleAuthLayer"
        val USER_ID = stringPreferencesKey("apple_auth_user_id")
        val IDENTITY_TOKEN = stringPreferencesKey("apple_auth_identity_token")
        val REFRESH_TOKEN = stringPreferencesKey("apple_auth_refresh_token")
    }
}

@OptIn(ExperimentalEncodingApi::class)
internal fun parseAppleJwtClaim(token: String, claim: String): String? = try {
    val parts = token.split('.')
    if (parts.size < 2) null
    else {
        val decoded = Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[1])
        val obj = Json.decodeFromString<JsonObject>(decoded.decodeToString())
        obj[claim]?.toString()?.trim('"')
    }
} catch (ex: Throwable) { null }

@OptIn(ExperimentalEncodingApi::class)
internal fun parseAppleJwtExpiration(token: String): LocalDateTime? = try {
    val parts = token.split('.')
    if (parts.size < 2) null
    else {
        val decoded = Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[1])
        val obj = Json.decodeFromString<JsonObject>(decoded.decodeToString())
        val exp = obj["exp"]?.toString()?.toLongOrNull() ?: return null
        Instant.fromEpochSeconds(exp).toLocalDateTime(TimeZone.currentSystemDefault())
    }
} catch (ex: Throwable) { null }
```

- [ ] **Step 4: Run tests — expect PASS**

```bash
./gradlew :composeApp:testDebugUnitTest --tests "*.AppleJwtHelpersTest"
```

Expected: 8 tests pass, 0 failures.

- [ ] **Step 5: Verify full build**

```bash
./gradlew :composeApp:assembleGoogleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AndroidAppleAuthLayer.kt \
        composeApp/src/androidUnitTest/kotlin/ru/alexeystarchikov/moneywallet/synchronization/data/service/AppleJwtHelpersTest.kt
git commit -m "feat: add AndroidAppleAuthLayer with OAuth2 flow and AppleCallbackEvent"
```

---

## Task 4: SignInHandlerActivity — Apple callback branch

**Files:**
- Modify: `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/SignInHandlerActivity.kt`

- [ ] **Step 1: Add import**

At the top of `SignInHandlerActivity.kt`, add the import for `AppleCallbackEvent`:

```kotlin
import ru.alexeystarchikov.moneywallet.synchronization.data.service.AppleCallbackEvent
```

- [ ] **Step 2: Update processUri**

Find the existing `processUri` function (around line 151):

```kotlin
private fun processUri(uri: Uri) {
    if (uri.host == "yandex.oauth" && uri.scheme == "yauth") {
        val code = uri.getQueryParameter("code")
        val jwt = uri.getQueryParameter("jwt")
        Log.d("", "Received $code")
        GlobalBus.post(YALWrapperImpl.YALEvent(code ?: "", jwt.toBoolean()), retain = false)
        finish()
    }
}
```

Replace with:

```kotlin
private fun processUri(uri: Uri) {
    if (uri.host == "yandex.oauth" && uri.scheme == "yauth") {
        val code = uri.getQueryParameter("code")
        val jwt = uri.getQueryParameter("jwt")
        Log.d("", "Received $code")
        GlobalBus.post(YALWrapperImpl.YALEvent(code ?: "", jwt.toBoolean()), retain = false)
        finish()
    } else if (uri.scheme == "apple-auth" && uri.host == "apple-callback") {
        val code = uri.getQueryParameter("code") ?: ""
        val state = uri.getQueryParameter("state") ?: ""
        GlobalBus.post(AppleCallbackEvent(code, state), retain = false)
        finish()
    }
}
```

- [ ] **Step 3: Build**

```bash
./gradlew :composeApp:assembleGoogleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/SignInHandlerActivity.kt
git commit -m "feat: handle apple-auth callback URI in SignInHandlerActivity"
```

---

## Task 5: AndroidManifest — intent filter

**Files:**
- Modify: `androidApp/src/main/AndroidManifest.xml`

- [ ] **Step 1: Add intent filter**

Find the `SignInHandlerActivity` declaration in `androidApp/src/main/AndroidManifest.xml`. It currently looks like:

```xml
<activity
    android:name=".SignInHandlerActivity"
    android:exported="true"
    android:launchMode="singleTask"
    android:taskAffinity=""
    android:excludeFromRecents="true">
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />

        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />

        <data android:scheme="yauth" />
    </intent-filter>
</activity>
```

Add a second `<intent-filter>` block immediately after the existing one, inside the same `<activity>` tag:

```xml
<activity
    android:name=".SignInHandlerActivity"
    android:exported="true"
    android:launchMode="singleTask"
    android:taskAffinity=""
    android:excludeFromRecents="true">
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />

        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />

        <data android:scheme="yauth" />
    </intent-filter>
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />

        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />

        <data android:scheme="apple-auth" android:host="apple-callback" />
    </intent-filter>
</activity>
```

- [ ] **Step 2: Build**

```bash
./gradlew :androidApp:assembleGoogleDebug
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add androidApp/src/main/AndroidManifest.xml
git commit -m "feat: register apple-auth URI scheme for Apple sign-in callback"
```

---

## Task 6: DI registration

**Files:**
- Modify: `composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/di/Modules.android.kt`

- [ ] **Step 1: Add import**

At the top of `Modules.android.kt`, add:

```kotlin
import ru.alexeystarchikov.moneywallet.synchronization.data.service.AndroidAppleAuthLayer
```

- [ ] **Step 2: Register in synchronizationModule**

In `Modules.android.kt`, find the line:

```kotlin
    single<AuthLayerWrapper>(named("GenericSync")) {
```

Insert the following block **immediately before** it:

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

Everything else in `synchronizationModule` remains unchanged.
```

- [ ] **Step 3: Build all flavors**

```bash
./gradlew :androidApp:assembleGoogleDebug :androidApp:assembleHuaweiDebug :androidApp:assembleRustoreDebug
```

Expected: all three BUILD SUCCESSFUL

- [ ] **Step 4: Run all unit tests**

```bash
./gradlew :composeApp:testDebugUnitTest
```

Expected: all tests pass, including the new `AndroidAppleClientSecretGeneratorTest` and `AppleJwtHelpersTest`.

- [ ] **Step 5: Commit**

```bash
git add composeApp/src/androidMain/kotlin/ru/alexeystarchikov/moneywallet/di/Modules.android.kt
git commit -m "feat: register AndroidAppleAuthLayer in Android synchronization DI module"
```

---

## Task 7: Relay server update (external — document only)

The relay server must be updated before end-to-end testing is possible. This is tracked separately.

**Required relay behaviour:**

| Incoming state param | Redirect target |
|---|---|
| Plain UUID (no `\|`) | `http://localhost:{APPLE_CALLBACK_PORT}?code=CODE&state=STATE` (existing desktop) |
| `{UUID}\|android` | `apple-auth://apple-callback?code=CODE&state=STATE` (new) |

The relay receives the `state` query parameter from Apple's redirect, inspects it for the `|android` suffix, and redirects accordingly. No change to the registered Apple `redirect_uri` — the same `APPLE_RELAY_URL` is used for both platforms.

---

## Task 8: Manual smoke test checklist

Run after the relay server is updated.

- [ ] Install a debug build on a physical Android device (emulators may not handle custom URI schemes well)
- [ ] In the sync settings screen, select "Apple" as the provider
- [ ] Tap "Sign in" — browser should open at `https://appleid.apple.com/auth/authorize`
- [ ] Authenticate with an Apple ID that has previously signed in on iOS or Desktop
- [ ] After authentication: browser should redirect to relay → relay redirects to `apple-auth://apple-callback?code=...&state=...` → app receives callback → sync begins
- [ ] Verify: sync completes successfully (same data as iOS/Desktop)
- [ ] Force-close and reopen the app — verify silent refresh works (no browser opens)
- [ ] Sign out from sync settings → verify `SignedOut` state and DataStore is cleared
- [ ] Re-open sync settings → verify `NeedToSignIn` state is shown
