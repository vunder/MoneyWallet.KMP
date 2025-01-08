package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.fragment.app.FragmentActivity
import com.yandex.authsdk.YandexAuthLoginOptions
import com.yandex.authsdk.YandexAuthOptions
import com.yandex.authsdk.YandexAuthResult
import com.yandex.authsdk.YandexAuthSdk
import com.yandex.authsdk.YandexAuthToken
import com.yandex.authsdk.internal.strategy.LoginType
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.util.Calendar
import java.util.Date
import java.util.Locale

class YALWrapperImpl(
    scopes: Array<String>,
    private val jwtResult: Boolean = true,
    appContext: Context,
    private val client: HttpClient,
    private val json: Json
) : AuthLayerBase("SyncYALWrapper", scopes) {
    private var jwt: String? = null
    private var userInfo: YandexUserInfo? = null
    private var oauthToken: YandexAuthToken? = null
    private val _preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                appContext,
                getStorageName()
            )
        ),
        produceFile = { appContext.preferencesDataStoreFile(getStorageName()) }
    )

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

    override fun doSignin(activity: Activity, canUseInteractiveFlow: Boolean) {
        updateState(AuthState.SigningIn)
        if (checkToken()) {
            updateState(AuthState.SignedIn)
            return
        }
        CoroutineScope(Dispatchers.Default).launch {
            if (doSigninInternal(activity)) {
                saveToken()
                updateState(AuthState.SignedIn)
            } else {
                resetState()
            }
        }
    }

    override fun doSignin(context: Context) {
        updateState(AuthState.GettingTokenSilently)
        if (checkToken()) {
            updateState(AuthState.SignedIn)
            return
        }
        clearToken()
        if (context !is FragmentActivity) {
            updateState(AuthState.NeedToSignIn)
            return
        }

        val hasToken = runBlocking {
            _preferences.data
                .map { it.contains(TOKEN_VALUE) && it.contains(TOKEN_EXPIRES) }
                .first()
        }
        if (hasToken) {
            CoroutineScope(Dispatchers.Default).launch {
                if (doSigninInternal(context)) {
                    saveToken()
                    updateState(AuthState.SignedIn)
                } else {
                    resetState()
                }
            }
        } else {
            updateState(AuthState.NeedToSignIn)
        }
    }

    override fun signOut(): Flow<Boolean> {
        if (oauthToken == null)
            return flowOf(false)

        updateState(AuthState.SigningOut)
        onTokenExpired()
        updateState(AuthState.SignedOut)
//        val channel = Channel<Boolean>()
//        msalApp?.signOut(getSignOutListener(channel))
//        return channel.consumeAsFlow()
        return flowOf(true)
    }

    override fun getTokenExpiration(): Date? {
        if (oauthToken != null) {
            return Calendar.getInstance(Locale.getDefault()).apply {
                add(Calendar.SECOND, oauthToken!!.expiresIn.toInt())
            }.time
        }
        return null
    }

    override fun onTokenExpired() {
        if (oauthToken != null) {
            runBlocking {
                _preferences.edit { it.clear() }
            }
        }
        clearToken()
    }

    private fun clearToken() {
        oauthToken = null
        jwt = null
        userInfo = null
    }

    private fun getStorageName() = "${name}_$jwtResult"

    private fun checkToken(): Boolean {
        var tokenValue = ""
        var tokenExpires = 0L
        var timeStamp = 0L
        var userInfoString = ""
        var jwtString = ""
        runBlocking {
            _preferences.data
                .map {
                    tokenValue = it[TOKEN_VALUE] ?: ""
                    tokenExpires = it[TOKEN_EXPIRES] ?: 0L
                    timeStamp = it[TIME_STAMP] ?: 0L
                    userInfoString = it[USER_INFO] ?: ""
                    jwtString = it[JWT] ?: ""
                }
                .first()
        }
        if (tokenValue.isNotBlank() && tokenExpires > 0) {
            val token = YandexAuthToken(
                tokenValue,
                tokenExpires
            )
            val tokenExpirationTime = Instant.fromEpochMilliseconds(timeStamp + tokenExpires)
                .toLocalDateTime(TimeZone.currentSystemDefault())
            if (currentLocalDateTime() < tokenExpirationTime) {
                oauthToken = token
                if (userInfoString.isNotBlank())
                    userInfo = json.decodeFromString(userInfoString)
                if (jwtString.isNotBlank())
                    jwt = jwtString.trimEnd('\n')
                return true
            }
        }
        return false
    }

    private suspend fun doSigninInternal(activity: Activity): Boolean {
        val channel = Channel<YandexAuthToken?>()
        val sdk = YandexAuthSdk.create(YandexAuthOptions(activity, loggingEnabled = true))
        val contract = (activity as FragmentActivity).activityResultRegistry.register(
            name,
            sdk.contract
        ) {
            if (it is YandexAuthResult.Success) {
                channel.trySend(it.token)
            } else {
                if (it is YandexAuthResult.Failure)
                    CrashesHelper.logError(
                        it.exception,
                        "YALWrapperImpl.doSigninInternal.error",
                        it.exception.errors.mapIndexed { index, s -> "error $index" to s }
                            .toMap().toMutableMap()
                    )
                else if (it is YandexAuthResult.Cancelled)
                    CrashesHelper.logError(Throwable(), "YALWrapperImpl.doSigninInternal.calcelled")
                channel.trySend(null)
            }
        }
        contract.launch(YandexAuthLoginOptions(LoginType.NATIVE))
        oauthToken = channel.receive()
        contract.unregister()
        if (oauthToken == null) {
            resetState()
            return false
        }

        if (!jwtResult)
            return true

        try {
            val response = client.get("https://login.yandex.ru/info") {
                headers.append(HttpHeaders.Authorization, "OAuth ${oauthToken?.value}")
            }

            if (response.status.isSuccess()) {
                userInfo = response.body()
            } else {
                CrashesHelper.logError(response, "YALWrapper.doSigninInternal")
                throw Throwable(response.bodyAsText())
            }

            jwt = sdk.getJwt(oauthToken!!).trimEnd('\n')

            return true
        } catch (ex: Exception) {
            clearToken()
            CrashesHelper.logError(ex, "YAL.doSigninInternal")
            return false
        }
    }

    private fun saveToken() = runBlocking {
        _preferences.edit {
            it[TOKEN_VALUE] = oauthToken!!.value
            it[TOKEN_EXPIRES] = oauthToken!!.expiresIn
            it[TIME_STAMP] = Clock.System.now().toEpochMilliseconds()
            if (userInfo != null)
                it[USER_INFO] = json.encodeToString(userInfo!!)
            if (!jwt.isNullOrEmpty())
                it[JWT] = jwt!!
        }
    }

    private companion object {
        val TOKEN_VALUE = stringPreferencesKey("yandex_auth_token_value")
        val TOKEN_EXPIRES = longPreferencesKey("yandex_auth_token_expires")
        val TIME_STAMP = longPreferencesKey("yandex_auth_time_stamp")
        val USER_INFO = stringPreferencesKey("yandex_auth_user_into")
        val JWT = stringPreferencesKey("yandex_auth_jwt")
    }
}
