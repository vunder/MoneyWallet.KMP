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
                "&scope=name%20email" +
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
        } catch (ex: kotlinx.coroutines.CancellationException) {
            resetState()
            throw ex
        } finally {
            server.stop(0)
        }
    }

    private fun buildCallbackServer(deferred: CompletableDeferred<Map<String, String>>): HttpServer {
        val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0)
        server.createContext("/") { exchange ->
            val params = parseQueryParams(exchange.requestURI.query ?: "")
            val html = SUCCESS_HTML.toByteArray()
            try {
                exchange.responseHeaders["Content-Type"] = listOf("text/html; charset=UTF-8")
                exchange.sendResponseHeaders(200, html.size.toLong())
                exchange.responseBody.use { it.write(html) }
            } finally {
                deferred.complete(params)
            }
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
