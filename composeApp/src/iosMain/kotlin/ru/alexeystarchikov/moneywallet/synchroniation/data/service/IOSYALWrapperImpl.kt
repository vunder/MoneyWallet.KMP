package ru.alexeystarchikov.moneywallet.synchroniation.data.service

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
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
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import platform.AdSupport.ASIdentifierManager
import platform.AuthenticationServices.ASAuthorizationAppleIDProvider
import platform.AuthenticationServices.ASAuthorizationController
import platform.AuthenticationServices.ASAuthorizationControllerRequestOptions
import platform.Foundation.NSDictionary
import platform.Foundation.NSURL
import platform.Foundation.dictionary
import platform.UIKit.UIApplication
import platform.UIKit.UIDevice
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthenticationProvider
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.data.service.AuthLayerBase
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Instant

@OptIn(ExperimentalEncodingApi::class)
class IOSYALWrapperImpl(
    private val clientId: String,
    private val clientSecret: String,
    scopes: Array<String>,
    private val jwtResult: Boolean = true,
    dataStoreFactory: DataStoreFactory,
    private val client: HttpClient,
    private val json: Json,
    timeService: TimeService,
    private val crashLogger: CrashLogger
) : AuthLayerBase("SyncYALWrapper", scopes, timeService), SynchronizationAuthenticationProvider,
    CloudStorageAuthenticationProvider {
    private var _receiver: EventsReceiver? = null

    private val redirectUrl = "mwapp://oauth.yandex.ru/"

    private var jwt: String? = null
    private var userInfo: YandexUserInfo? = null
    private var oauthToken: YandexTokenResponse? = null
    private var tokenTimestamp: Long = 0L
    private val _preferences = dataStoreFactory.create("${name}_$jwtResult")

    override val syncProvider: SyncAuthProvider
        get() = SyncAuthProvider.Yandex

    override val storageProvider: CloudStorageAuthProvider
        get() = CloudStorageAuthProvider.Yandex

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

    override suspend fun doSignin(canUseInteractiveFlow: Boolean) {
        val appleIDProvider = ASAuthorizationAppleIDProvider()
        appleIDProvider.getCredentialStateForUserID("") { a, b ->
        }
        val controller = ASAuthorizationController(listOf(appleIDProvider.createRequest()))
        controller.delegate()
        updateState(AuthState.SigningIn)
        if (checkToken()) {
            updateState(AuthState.SignedIn)
            return
        }
        if (!canUseInteractiveFlow) {
            resetState()
            return
        }

        _receiver = EventsReceiver()
        _receiver?.subscribe<YALEvent> {
            Log.d("", "IOSYALWrapperImpl ${it.code}")
            if (it.code.isNotEmpty()) {
                CoroutineScope(Dispatchers.IO).launch {
                    val response = accessTokenRequest(it.code)
                    if (response.status.isSuccess()) {
                        processTokenResponse(response)
                    } else {
                        Log.d(
                            TAG,
                            "Access token request error: ${response.status}. ${response.bodyAsText()}"
                        )
                        resetState()
                    }
                }
            } else {
                Log.e(TAG, "No code")
                resetState()
            }
            _receiver?.unsubscribe()
        }
        val url =
            "https://oauth.yandex.ru/authorize?response_type=code&client_id=$clientId&redirect_uri=$redirectUrl&${getDeviceIdAndName()}"
        UIApplication.sharedApplication.openURL(
            NSURL(string = url),
            NSDictionary.dictionary(),
            null
        )
    }

    private fun getDeviceIdAndName(): String =
        "device_id=${getDeviceId()}&device_name=${UIDevice.currentDevice.name}"

    private fun getDeviceId(): String =
        UIDevice.currentDevice.identifierForVendor?.UUIDString
            ?: ASIdentifierManager.sharedManager().advertisingIdentifier.UUIDString

    data class YALEvent(val code: String)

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
            CoroutineScope(Dispatchers.IO).launch {
                val oldToken = json.decodeFromString<YandexTokenResponse>(token)
                val response = refreshTokenRequest(oldToken.refreshToken)
                if (response.status.isSuccess()) {
                    processTokenResponse(response)
                } else {
                    Log.d(
                        TAG,
                        "Refresh token request error: ${response.status}. ${response.bodyAsText()}"
                    )
                    resetState()
                }
            }
        } else {
            Log.w(TAG, "No saved token info. Must sign-in")
            updateState(AuthState.NeedToSignIn)
        }
    }

    override fun signOut(): Flow<Boolean> = flow {
        if (oauthToken == null)
            emit(false)

        updateState(AuthState.SigningOut)
        val response = revokeTokenRequest(oauthToken!!.value)
        if (response.status.isSuccess()) {
            Log.d(TAG, "Token revoke result. ${response.bodyAsText()}")
        } else {
            Log.e(TAG, "Token revoke request error. ${response.status}. ${response.bodyAsText()}")
        }
        onTokenExpired()
        updateState(AuthState.SignedOut)
        emit(true)
        Log.d("IOSYALWrapperImpl", "Stopping token refresh worker")
        cancelBackupTokenRefreshFunction()
    }

    override suspend fun getTokenExpiration(): LocalDateTime? {
        if (oauthToken == null)
            checkToken()
        if (oauthToken != null && tokenTimestamp > 0) {
            return Instant.fromEpochMilliseconds(
                tokenTimestamp + oauthToken!!.expiresIn.toInt()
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
        tokenTimestamp = 0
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
                tokenTimestamp = timeStamp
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

    private fun getHeaderForBasicAuth(): String =
        Base64.encode("$clientId:$clientSecret".encodeToByteArray())

    private suspend fun accessTokenRequest(code: String): HttpResponse {
        val header = getHeaderForBasicAuth()
        val response = client.post("https://oauth.yandex.ru/token") {
            headers.append(HttpHeaders.Authorization, "Basic $header")
            contentType(ContentType.Application.FormUrlEncoded)
            setBody("grant_type=authorization_code&code=$code&${getDeviceIdAndName()}")
        }
        return response
    }

    private suspend fun refreshTokenRequest(refreshToken: String): HttpResponse {
        val header = getHeaderForBasicAuth()
        val response = client.post("https://oauth.yandex.ru/token") {
            headers.append(HttpHeaders.Authorization, "Basic $header")
            contentType(ContentType.Application.FormUrlEncoded)
            setBody("grant_type=refresh_token&code=$refreshToken")
        }
        return response
    }

    private suspend fun processTokenResponse(response: HttpResponse) {
        val tokenResponse = response.body<YandexTokenResponse>()
        if (tokenResponse.error.isEmpty() && tokenResponse.errorCode.isEmpty()) {
            // Getting JWT
            val jwtResponse = jwtRequest(tokenResponse.value)
            if (jwtResponse.status.isSuccess()) {
                oauthToken = tokenResponse
                jwt = jwtResponse.bodyAsText().trimEnd('\n')
                userInfo = getUserInfo(tokenResponse.value)
                saveToken()
                updateState(AuthState.SignedIn)
                Log.d("IOSYALWrapperImpl", "Launching token refresh worker")
                scheduleBackupTokenRefreshFunction()
            } else {
                Log.e(TAG, "JWT error: ${jwtResponse.status}. ${jwtResponse.bodyAsText()}")
                resetState()
            }
        } else {
            Log.e(
                TAG,
                "Error in token response. Error=${tokenResponse.error} ErrorCode=${tokenResponse.errorCode}"
            )
            resetState()
        }
    }

    private suspend fun jwtRequest(token: String): HttpResponse {
        val jwtResponse = client.get("https://login.yandex.ru/info?format=jwt") {
            headers.append(
                HttpHeaders.Authorization,
                "OAuth $token"
            )
        }
        return jwtResponse
    }

    private suspend fun getUserInfo(token: String): YandexUserInfo? {
        val response = client.get("https://login.yandex.ru/info") {
            headers.append(HttpHeaders.Authorization, "OAuth $token")
        }

        if (response.status.isSuccess()) {
            return response.body<YandexUserInfo>()
        } else {
            crashLogger.logError(response, "YALWrapper.doSigninInternal")
            clearToken()
            return null
        }
    }

    private suspend fun revokeTokenRequest(token: String): HttpResponse {
        val header = getHeaderForBasicAuth()
        val response = client.post("https://oauth.yandex.ru/revoke_token") {
            headers.append(HttpHeaders.Authorization, "Basic $header")
            contentType(ContentType.Application.FormUrlEncoded)
            setBody("access_token=$token")
        }
        return response
    }

    private suspend fun saveToken() {
        tokenTimestamp = timeService.getTime()
        _preferences.edit {
            it[TOKEN] = json.encodeToString(oauthToken!!)
            it[TIME_STAMP] = tokenTimestamp
            if (userInfo != null)
                it[USER_INFO] = json.encodeToString(userInfo!!)
            if (!jwt.isNullOrEmpty())
                it[JWT] = jwt!!
        }
    }

    private companion object {
        val TAG = this::class.simpleName ?: "JVMYAL"
        val TOKEN = stringPreferencesKey("yandex_auth_token")
        val TIME_STAMP = longPreferencesKey("yandex_auth_time_stamp")
        val USER_INFO = stringPreferencesKey("yandex_auth_user_into")
        val JWT = stringPreferencesKey("yandex_auth_jwt")
    }
}

@Suppress("unused")
fun notify(code: String) {
    GlobalBus.post(IOSYALWrapperImpl.YALEvent(code))
}
