package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.ktor.client.HttpClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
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
    private val _preferences = dataStoreFactory.create("apple_auth")

    override val syncProvider: SyncAuthProvider get() = SyncAuthProvider.Apple
    override val authHeader: String get() = identityToken?.let { "Bearer $it" } ?: ""
    override val userId: String get() = storedUserId ?: ""

    private val tokenProxy = AppleTokenProxyClient(client, BuildKonfig.APPLE_TOKEN_PROXY_URL)
    private var pendingNonce: String? = null

    override suspend fun doSignin(canUseInteractiveFlow: Boolean) {
        updateState(AuthState.SigningIn)

        if (identityToken != null) {
            updateState(AuthState.GettingTokenSilently)
            commitState(AuthState.SignedIn)
            return
        }

        val savedRefresh = readSecret(REFRESH_TOKEN)
        if (savedRefresh != null) {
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
        pendingNonce = UUID.randomUUID().toString()

        val deferred = CompletableDeferred<Pair<String, String>>()

        val receiver = EventsReceiver()
        receiver.subscribe<AppleCallbackEvent> { event ->
            deferred.complete(event.code to event.state)
        }

        val authUrl = "https://appleid.apple.com/auth/authorize" +
            "?client_id=${UrlEncoderUtil.encode(BuildKonfig.APPLE_SERVICES_ID)}" +
            "&redirect_uri=${UrlEncoderUtil.encode(BuildKonfig.APPLE_RELAY_URL)}" +
            "&response_type=code" +
            "&scope" +
            "&response_mode=query" +
            "&state=${UrlEncoderUtil.encode(pendingStateParam!!)}" +
            "&nonce=${UrlEncoderUtil.encode(pendingNonce!!)}"

        val browserIntent = Intent(Intent.ACTION_VIEW, authUrl.toUri())
            .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        try {
            context.startActivity(browserIntent)
        } catch (ex: android.content.ActivityNotFoundException) {
            Log.e(TAG, "No browser found for Apple sign-in: ${ex.message}")
            receiver.unsubscribe()
            resetState()
            return
        }

        try {
            val result = withTimeoutOrNull(120_000L) { deferred.await() }
            if (result == null) {
                Log.w(TAG, "Apple auth timed out")
                resetState()
                return
            }
            val (code, state) = result
            if (state != pendingStateParam) {
                Log.e(TAG, "Apple auth state nonce mismatch — possible CSRF")
                resetState()
                return
            }
            if (code.isEmpty()) {
                Log.w(TAG, "Empty code in Apple callback")
                resetState()
                return
            }
            handleTokenResponse(tokenProxy.exchangeCode(code), expectedNonce = pendingNonce)
        } catch (ex: CancellationException) {
            resetState()
            throw ex
        } finally {
            receiver.unsubscribe()
        }
    }

    override suspend fun doSignin() = doSignin(false)

    private suspend fun tryRefresh(refreshToken: String): Boolean {
        handleTokenResponse(tokenProxy.refresh(refreshToken), expectedNonce = null)
        return currentState == AuthState.SignedIn
    }
    private suspend fun handleTokenResponse(tokenResponse: AppleTokenResponse?, expectedNonce: String?) {
        if (tokenResponse == null) {
            resetState()
            return
        }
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
        // refreshed id_tokens carry no nonce; only the interactive exchange is checked
        if (expectedNonce != null && !appleNonceMatches(idToken, expectedNonce)) {
            Log.e(TAG, "Apple id_token nonce mismatch")
            resetState()
            return
        }
        val sub = parseAppleJwtClaim(idToken, "sub", crashLogger) ?: run {
            Log.e(TAG, "No sub claim in Apple id_token")
            resetState()
            return
        }
        identityToken = idToken
        storedUserId = sub
        try {
            saveCredentials(idToken, sub, tokenResponse.refreshToken)
        } catch (ex: Exception) {
            crashLogger.logError(ex, "AndroidAppleAuthLayer.saveCredentials")
            resetState()
            return
        }
        commitState(AuthState.SignedIn)
        Log.d("AndroidAppleAuthLayer", "Launching token refresh worker")
        TokenRefreshWorker.launchPeriodically(context)
    }

    override suspend fun getTokenExpiration(): LocalDateTime? {
        val token = identityToken ?: run {
            val saved = readSecret(IDENTITY_TOKEN) ?: return null
            identityToken = saved
            storedUserId = _preferences.data.map { it[USER_ID] ?: "" }.first().ifBlank { null }
            saved
        }
        return parseAppleJwtExpiration(token, crashLogger)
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
        Log.d("AndroidAppleAuthLayer", "Stopping token refresh worker")
        TokenRefreshWorker.cancel(context)
    }

    private suspend fun saveCredentials(token: String, userId: String, refreshToken: String?) {
        _preferences.edit {
            it[IDENTITY_TOKEN] = AppleTokenCipher.encrypt(token)
            it[USER_ID] = userId
            if (refreshToken != null) it[REFRESH_TOKEN] = AppleTokenCipher.encrypt(refreshToken)
        }
    }

    /** Decrypted value, or null; an undecryptable (legacy plaintext) value clears the session so the user signs in once more. */
    private suspend fun readSecret(key: Preferences.Key<String>): String? {
        val stored = _preferences.data.map { it[key] ?: "" }.first()
        if (stored.isEmpty()) return null
        return runCatching { AppleTokenCipher.decrypt(stored) }.getOrNull() ?: run {
            _preferences.edit { it.clear() }
            null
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
internal fun parseAppleJwtClaim(token: String, claim: String, crashLogger: CrashLogger? = null): String? = try {
    val parts = token.split('.')
    if (parts.size < 2) null
    else {
        val decoded = Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[1])
        val obj = Json.decodeFromString<JsonObject>(decoded.decodeToString())
        obj[claim]?.toString()?.trim('"')
    }
} catch (ex: Throwable) {
    crashLogger?.logError(ex, "AndroidAppleAuthLayer.parseAppleJwtClaim")
    null
}

internal fun appleNonceMatches(idToken: String, nonce: String): Boolean =
    parseAppleJwtClaim(idToken, "nonce") == nonce

@OptIn(ExperimentalEncodingApi::class)
internal fun parseAppleJwtExpiration(token: String, crashLogger: CrashLogger? = null): LocalDateTime? = try {
    val parts = token.split('.')
    if (parts.size < 2) null
    else {
        val decoded = Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[1])
        val obj = Json.decodeFromString<JsonObject>(decoded.decodeToString())
        val exp = obj["exp"]?.toString()?.toLongOrNull() ?: return null
        Instant.fromEpochSeconds(exp).toLocalDateTime(TimeZone.currentSystemDefault())
    }
} catch (ex: Throwable) {
    crashLogger?.logError(ex, "AndroidAppleAuthLayer.parseAppleJwtExpiration")
    null
}
