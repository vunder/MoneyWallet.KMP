package ru.alexeystarchikov.moneywallet.synchronization.data.service

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpHandler
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.awt.Desktop
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
class JVMYALAuthLayer(
    scopes: Array<String>,
    private val jwtResult: Boolean = true,
    dataStoreFactory: DataStoreFactory,
    private val client: HttpClient,
    private val json: Json,
    timeService: TimeService
) : AuthLayerBase("SyncYALWrapper", scopes, timeService) {
    private val DEFAULT_SUCCESS_MESSAGE: String =
        "<html><head><title>Authentication Complete</title></head>" +
                "  <body> Authentication complete. You can close the browser and return to the application." +
                "  </body></html>"

    private val DEFAULT_FAILURE_MESSAGE: String =
        "<html><head><title>Authentication Failed</title></head> " +
                "<body> Authentication failed. You can return to the application. Feel free to close this browser tab. " +
                "</br></br></br></br> Error details: error {0} error_description: {1} </body> </html>"

    private var jwt: String? = null
    private var userInfo: YandexUserInfo? = null
    private var oauthToken: YandexTokenResponse? = null
    private val _preferences = dataStoreFactory.create("yal_auth_storage")

    override val authHeader: String
        get() =
            if (jwtResult)
                if (jwt.isNullOrBlank()) "" else "Bearer $jwt"
            else
                if (oauthToken == null) "" else "OAuth ${oauthToken?.value}"

    override val userId: String
        get() = userInfo?.psuid ?: "" // Not Signed-In

    @Serializable
    data class YandexUserInfo(
        val login: String,
        val id: String,
        @SerialName("client_id")
        val clientId: String,
        val uid: String? = null,
        val psuid: String
    )

    @Serializable
    data class YandexTokenResponse(
        @SerialName("token_type")
        val type: String = "",
        @SerialName("access_token")
        val value: String = "",
        @SerialName("expires_in")
        val expiresIn: Long = 0,
        @SerialName("refresh_token")
        val refreshToken: String = "",
//        @SerialName("scope")
//        val scope: String = "",

        @SerialName("error_description")
        val error: String = "",
        @SerialName("error")
        val errorCode: String = ""
    )

//    @Serializable
//    data class YandexRefreshTokenResponse(
//        @SerialName("token_type")
//        val type: String = "",
//        @SerialName("access_token")
//        val value: String = "",
//        @SerialName("expires_in")
//        val expiresIn: Long = 0,
//        @SerialName("refresh_token")
//        val refreshToken: String = "",
//
//        @SerialName("error_description")
//        val error: String = "",
//        @SerialName("error")
//        val errorCode: String = ""
//    )

    override suspend fun doSignin(canUseInteractiveFlow: Boolean) {
        updateState(AuthState.SigningIn)
        if (checkToken()) {
            updateState(AuthState.SignedIn)
            return
        }
        if (!canUseInteractiveFlow) {
            resetState()
            return
        }

        CoroutineScope(Dispatchers.Default).launch {
            val url =
                "https://oauth.yandex.ru/authorize?response_type=code&client_id=4abd8c6ecda64839a6b98469effa898b&redirect_uri=http://localhost:17456"
            Desktop.getDesktop().browse(URI(url))


            //Originally this created a listener on the wildcard address from InetSocketAddress(port), which could cause firewall issues:
            // https://github.com/AzureAD/microsoft-authentication-library-for-java/issues/796
            //Since only loopback addresses are allowed for the flow that uses this listener, we now just use the loopback address instead
            val server =
                HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 17456), 0)
            server.createContext("/", object : HttpHandler {
                override fun handle(httpExchange: HttpExchange) {
                    if (!httpExchange.requestURI.path.equals("/", ignoreCase = true)) {
                        httpExchange.sendResponseHeaders(200, 0)
                        return
                    }

                    val parameters = httpExchange.requestURI.query
                        .split('&')
                        .map {
                            it.split('=').let { x ->
                                if (x.size > 1)
                                    Pair(x[0], x[1])
                                else
                                    Pair("", "")
                            }
                        }
                        .filter { it.first.isNotEmpty() && it.second.isNotEmpty() }
                        .toMap()
                    val code = parameters["code"] ?: ""

                    httpExchange.responseHeaders.set("Content-Type", "text/html; charset=UTF-8")
                    val responseBytes =
                        (if (code.isNotEmpty()) DEFAULT_SUCCESS_MESSAGE else DEFAULT_FAILURE_MESSAGE).toByteArray()
                    httpExchange.sendResponseHeaders(200, responseBytes.size.toLong())
                    httpExchange.responseBody.use { body ->
                        body.write(responseBytes)
                    }

                    server.stop(0)
                    resetState()
                }
            })
            server.start()

//            val connection = url.openConnection() as HttpURLConnection
//            connection.instanceFollowRedirects = true
//            val status = connection.responseCode
//            var code = ""
//            if (status == HttpURLConnection.HTTP_MOVED_PERM || status == HttpURLConnection.HTTP_MOVED_TEMP) {
//                val redirectedUrl = connection.getHeaderField("Location")
//                code = Url(redirectedUrl).parameters["state"] ?: ""
//            }
//            connection.disconnect()
//            if (code.isNotBlank()) {
//                val header =
//                    Base64.encode("4abd8c6ecda64839a6b98469effa898b:c0df691ed752492f80d1bcd7e251f6ae".encodeToByteArray())
//                val response = client.post("https://oauth.yandex.ru/") {
//                    headers.append(HttpHeaders.Authorization, "Basic $header")
//                    contentType(ContentType.Application.FormUrlEncoded)
//                    setBody("grant_type=authorization_code&code=$code")
//                }
//                if (response.status.isSuccess()) {
//                    val token = response.body<YandexTokenResponse>()
//                    if (token.error.isEmpty() && token.errorCode.isEmpty()) {
//                        // Getting JWT
//                        val jwtResponse = client.get("https://login.yandex.ru/info?format=jwt") {
//                            headers.append(HttpHeaders.Authorization, "OAuth ${token.value}")
//                        }
//                        if (jwtResponse.status.isSuccess()) {
//                            oauthToken = token
//                            jwt = jwtResponse.bodyAsText().trimEnd('\n')
//                            userInfo = getUserInfo(token.value)
//                            saveToken()
//                            updateState(AuthState.SignedIn)
//                        } else {
//                            resetState()
//                        }
//                    } else {
//                        Log.e(
//                            "JVMYALAuthLayer",
//                            "Code exchange error. Error=${token.error}. ErrorCode=${token.errorCode}"
//                        )
//                        resetState()
//                    }
//                } else {
//                    Log.e(
//                        "JVMYALAuthLayer",
//                        "Code exchange http error. ${response.status}. ${response.bodyAsText()}"
//                    )
//                    resetState()
//                }
//            } else {
//                Log.e("JVMYALAuthLayer", "Code is empty")
//                resetState()
//            }
        }
    }

    override suspend fun doSignin() {
        updateState(AuthState.GettingTokenSilently)
        if (checkToken()) {
            updateState(AuthState.SignedIn)
            return
        }
        clearToken()

        val token = _preferences.data
            .map { it[TOKEN] ?: "" }
            .first()
        if (token.isNotEmpty()) {
            CoroutineScope(Dispatchers.Default).launch {
                val header =
                    Base64.encode("4abd8c6ecda64839a6b98469effa898b:c0df691ed752492f80d1bcd7e251f6ae".encodeToByteArray())
                val oldToken = json.decodeFromString<YandexTokenResponse>(token)
                val response = client.post("https://oauth.yandex.ru/") {
                    headers.append(HttpHeaders.Authorization, "Basic $header")
                    contentType(ContentType.Application.FormUrlEncoded)
                    setBody("grant_type=refresh_token&code=${oldToken.refreshToken}")
                }
                if (response.status.isSuccess()) {
                    val tokenResponse = response.body<YandexTokenResponse>()
                    if (tokenResponse.error.isEmpty() && tokenResponse.errorCode.isEmpty()) {
                        // Getting JWT
                        val jwtResponse = client.get("https://login.yandex.ru/info?format=jwt") {
                            headers.append(
                                HttpHeaders.Authorization,
                                "OAuth ${tokenResponse.value}"
                            )
                        }
                        if (jwtResponse.status.isSuccess()) {
                            oauthToken = tokenResponse
                            jwt = jwtResponse.bodyAsText().trimEnd('\n')
                            userInfo = getUserInfo(tokenResponse.value)
                            saveToken()
                            updateState(AuthState.SignedIn)
                        } else {
                            resetState()
                        }
                    } else {
                        resetState()
                    }
                } else {
                    resetState()
                }
            }
        } else {
            updateState(AuthState.NeedToSignIn)
        }
    }

    override fun signOut(): Flow<Boolean> = flow {
        if (oauthToken == null)
            emit(false)

        updateState(AuthState.SigningOut)
        onTokenExpired()
        updateState(AuthState.SignedOut)
        emit(true)
    }

    override suspend fun getTokenExpiration(): LocalDateTime? {
        if (oauthToken != null) {
            return Instant.fromEpochMilliseconds(
                timeService.getTime() + oauthToken!!.expiresIn.toInt()
            ).toLocalDateTime(TimeZone.currentSystemDefault())
        }
        return null
    }

    override suspend fun onTokenExpired() {
        if (oauthToken != null) {
            _preferences.edit { it.clear() }
        }
        clearToken()
    }

    private fun clearToken() {
        oauthToken = null
        jwt = null
        userInfo = null
    }

    private suspend fun checkToken(): Boolean {
        var tokenString = ""
        var timeStamp = 0L
        var userInfoString = ""
        var jwtString = ""
        _preferences.data
            .map {
                tokenString = it[TOKEN] ?: ""
                timeStamp = it[TIME_STAMP] ?: 0L
                userInfoString = it[USER_INFO] ?: ""
                jwtString = it[JWT] ?: ""
            }
            .first()
        if (tokenString.isNotBlank()) {
            val token = json.decodeFromString<YandexTokenResponse>(tokenString)
            val tokenExpirationTime = Instant.fromEpochMilliseconds(timeStamp + token.expiresIn)
                .toLocalDateTime(TimeZone.currentSystemDefault())
            if (currentLocalDateTime() < tokenExpirationTime) {
                oauthToken = token
                if (userInfoString.isNotBlank())
                    userInfo = json.decodeFromString(userInfoString)
                if (jwtString.isNotBlank())
                    jwt = jwtString
                return true
            }
        }
        return false
    }

//    private suspend fun doSigninInternal(activity: Activity): Boolean {
//        val channel = Channel<YandexAuthToken?>()
//        val sdk = YandexAuthSdk.create(YandexAuthOptions(activity, loggingEnabled = true))
//        val contract = (activity as FragmentActivity).activityResultRegistry.register(
//            name,
//            sdk.contract
//        ) {
//            if (it is YandexAuthResult.Success) {
//                channel.trySend(it.token)
//            } else {
//                if (it is YandexAuthResult.Failure)
//                    CrashesHelper.logError(
//                        it.exception,
//                        "YALWrapperImpl.doSigninInternal.error",
//                        it.exception.errors.mapIndexed { index, s -> "error $index" to s }
//                            .toMap().toMutableMap()
//                    )
////                else if (it is YandexAuthResult.Cancelled)
////                    CrashesHelper.logError(Throwable(), "YALWrapperImpl.doSigninInternal.calcelled")
//                channel.trySend(null)
//            }
//        }
//        contract.launch(YandexAuthLoginOptions(LoginType.NATIVE))
//        oauthToken = channel.receive()
//        contract.unregister()
//        if (oauthToken == null) {
//            resetState()
//            return false
//        }
//
//        if (!jwtResult)
//            return true
//
//        try {
//            val response = client.get("https://login.yandex.ru/info") {
//                headers.append(HttpHeaders.Authorization, "OAuth ${oauthToken?.value}")
//            }
//
//            if (response.status.isSuccess()) {
//                userInfo = response.body()
//            } else {
//                CrashesHelper.logError(response, "YALWrapper.doSigninInternal")
//                clearToken()
//                return false
//            }
//
//            jwt = sdk.getJwt(oauthToken!!).trimEnd('\n')
//
//            return true
//        } catch (ex: Exception) {
//            clearToken()
//            CrashesHelper.logError(ex, "YAL.doSigninInternal")
//            return false
//        }
//    }

    private suspend fun getUserInfo(token: String): YandexUserInfo? {
        val response = client.get("https://login.yandex.ru/info") {
            headers.append(HttpHeaders.Authorization, "OAuth $token")
        }

        if (response.status.isSuccess()) {
            return response.body<YandexUserInfo>()
        } else {
            CrashesHelper.logError(response, "YALWrapper.doSigninInternal")
            clearToken()
            return null
        }
    }

    private suspend fun saveToken() {
        _preferences.edit {
            it[TOKEN] = json.encodeToString(oauthToken!!)
            it[TIME_STAMP] = Clock.System.now().toEpochMilliseconds()
            if (userInfo != null)
                it[USER_INFO] = json.encodeToString(userInfo!!)
            if (!jwt.isNullOrEmpty())
                it[JWT] = jwt!!
        }
    }

    private companion object {
        val TOKEN = stringPreferencesKey("yandex_auth_token")
        val TIME_STAMP = longPreferencesKey("yandex_auth_time_stamp")
        val USER_INFO = stringPreferencesKey("yandex_auth_user_into")
        val JWT = stringPreferencesKey("yandex_auth_jwt")
    }
}