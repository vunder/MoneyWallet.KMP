package ru.alexeystarchikov.moneywallet.synchronization.data.service

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDateTime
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
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
class JVMAppleAuthLayer(
    timeService: TimeService,
    dataStoreFactory: DataStoreFactory,
    private val client: HttpClient,
    private val crashLogger: CrashLogger
) : AuthLayerBase("sync-apple", emptyArray(), timeService), SynchronizationAuthenticationProvider {

    private val port = BuildKonfig.APPLE_CALLBACK_PORT
    private val servicesId = BuildKonfig.APPLE_SERVICES_ID
    private val relayUrl = BuildKonfig.APPLE_RELAY_URL
    private val tokenProxy = AppleTokenProxyClient(client, BuildKonfig.APPLE_TOKEN_PROXY_URL)
    // shortcut: tokens stay plaintext in DataStore off macOS; add a keyring library if Windows/Linux builds ship
    private val keychain = if (MacKeychain.isAvailable) MacKeychain(KEYCHAIN_SERVICE) else null

    private var identityToken: String? = null
    private var storedUserId: String? = null
    private val _preferences = dataStoreFactory.create("apple_auth")

    override val syncProvider: SyncAuthProvider get() = SyncAuthProvider.Apple
    override val authHeader: String get() = identityToken?.let { "Bearer $it" } ?: ""
    override val userId: String get() = storedUserId ?: ""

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
        runInteractiveFlow()
    }

    override suspend fun doSignin() = doSignin(false)

    private suspend fun runInteractiveFlow() {
        val stateNonce = UUID.randomUUID().toString()
        val nonce = UUID.randomUUID().toString()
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
                    "&scope" +
                "&response_mode=query" +
                "&state=$stateNonce" +
                "&nonce=$nonce"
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

            handleTokenResponse(tokenProxy.exchangeCode(code), expectedNonce = nonce)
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
            crashLogger.logError(ex, "JVMAppleAuthLayer.saveCredentials")
            resetState()
            return
        }
        commitState(AuthState.SignedIn)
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
        keychain?.let { store -> listOf(IDENTITY_TOKEN, REFRESH_TOKEN).forEach { runCatching { store.remove(it.name) } } }
        _preferences.edit { it.clear() }
    }

    override fun signOut(): Flow<Boolean> = flow {
        updateState(AuthState.SigningOut)
        onTokenExpired()
        commitState(AuthState.SignedOut)
        emit(true)
    }

    private suspend fun saveCredentials(token: String, userId: String, refreshToken: String?) {
        val store = keychain
        if (store != null) {
            store.set(IDENTITY_TOKEN.name, token)
            if (refreshToken != null) store.set(REFRESH_TOKEN.name, refreshToken)
        }
        _preferences.edit {
            it[USER_ID] = userId
            if (store == null) {
                it[IDENTITY_TOKEN] = token
                if (refreshToken != null) it[REFRESH_TOKEN] = refreshToken
            } else {
                // drop plaintext tokens saved by older versions
                it.remove(IDENTITY_TOKEN)
                it.remove(REFRESH_TOKEN)
            }
        }
    }

    /** With a keychain, plaintext tokens left by older versions are ignored and removed, so the user signs in once more. */
    private suspend fun readSecret(key: Preferences.Key<String>): String? {
        val store = keychain ?: return _preferences.data.first()[key]?.ifEmpty { null }
        if (_preferences.data.first().contains(key)) _preferences.edit { it.remove(key) }
        return runCatching { store.get(key.name) }.getOrNull()
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split('&').associate { pair ->
            val idx = pair.indexOf('=')
            if (idx < 0) pair to "" else pair.substring(0, idx) to pair.substring(idx + 1)
        }
    }

    private companion object {
        const val TAG = "JVMAppleAuthLayer"
        const val KEYCHAIN_SERVICE = "ru.alexeystarchikov.moneywallet.apple-auth"
        const val SUCCESS_HTML =
            "<html><head><title>Done</title></head><body>" +
            "Authentication complete. You can close this tab and return to the app." +
            "</body></html>"
        val USER_ID = stringPreferencesKey("apple_auth_user_id")
        val IDENTITY_TOKEN = stringPreferencesKey("apple_auth_identity_token")
        val REFRESH_TOKEN = stringPreferencesKey("apple_auth_refresh_token")
    }
}
