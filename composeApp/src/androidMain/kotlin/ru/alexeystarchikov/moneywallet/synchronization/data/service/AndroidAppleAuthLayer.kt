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
            "&state=${UrlEncoderUtil.encode(pendingStateParam!!)}"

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
            exchangeCode(code)
        } catch (ex: CancellationException) {
            resetState()
            throw ex
        } finally {
            receiver.unsubscribe()
        }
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
        val sub = parseAppleJwtClaim(idToken, "sub", crashLogger) ?: run {
            Log.e(TAG, "No sub claim in Apple id_token")
            resetState()
            return
        }
        identityToken = idToken
        storedUserId = sub
        saveCredentials(idToken, sub, tokenResponse.refreshToken)
        commitState(AuthState.SignedIn)
        Log.d("AndroidAppleAuthLayer", "Launching token refresh worker")
        TokenRefreshWorker.launchPeriodically(context)
    }

    override suspend fun getTokenExpiration(): LocalDateTime? {
        val token = identityToken ?: run {
            val saved = _preferences.data.map { it[IDENTITY_TOKEN] ?: "" }.first()
            if (saved.isBlank()) return null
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
