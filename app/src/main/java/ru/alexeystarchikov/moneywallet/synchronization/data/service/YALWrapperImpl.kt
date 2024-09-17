package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.fragment.app.FragmentActivity
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.yandex.authsdk.YandexAuthLoginOptions
import com.yandex.authsdk.YandexAuthOptions
import com.yandex.authsdk.YandexAuthResult
import com.yandex.authsdk.YandexAuthSdk
import com.yandex.authsdk.YandexAuthToken
import com.yandex.authsdk.internal.strategy.LoginType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.GET
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.readString
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.util.Calendar
import java.util.Date
import java.util.Locale

class YALWrapperImpl(
    scopes: Array<String>,
    private val jwtResult: Boolean = true,
    appContext: Context
) : AuthLayerBase("SyncYALWrapper", scopes) {
    private var jwt: String? = null
    private var userInfo: YandexUserInfo? = null
    private var oauthToken: YandexAuthToken? = null
    private val _preferences = appContext.getSharedPreferences(getStorageName(), Context.MODE_PRIVATE)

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

    private interface YandexApi {
        @GET("info")
        suspend fun getInfo(): YandexUserInfo
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        allowStructuredMapKeys = true
        coerceInputValues = true
        useArrayPolymorphism = true
    }

    override fun doSignin(activity: Activity, canUseInteractiveFlow: Boolean) {
        updateState(AuthState.SigningIn)
        if (checkToken(activity)) {
            updateState(AuthState.SignedIn)
            return
        }
        CoroutineScope(Dispatchers.Default).launch {
            if (doSigninInternal(activity)) {
                saveToken(activity)
                updateState(AuthState.SignedIn)
            } else {
                resetState()
            }
        }
    }

    override fun doSignin(context: Context) {
        updateState(AuthState.GettingTokenSilently)
        if (checkToken(context)) {
            updateState(AuthState.SignedIn)
            return
        }
        clearToken()
        if (context !is FragmentActivity) {
            updateState(AuthState.NeedToSignIn)
            return
        }

        val prefs = context.getSharedPreferences(getStorageName(), Context.MODE_PRIVATE)
        if (prefs.contains(TOKEN_VALUE) && prefs.contains(TOKEN_EXPIRES)) {
            CoroutineScope(Dispatchers.Default).launch {
                if (doSigninInternal(context)) {
                    saveToken(context)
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
        if (oauthToken != null)
            _preferences
                .edit()
                .remove(TOKEN_VALUE)
                .remove(TOKEN_EXPIRES)
                .remove(TIME_STAMP)
                .remove(USER_INFO)
                .remove(JWT)
                .apply()
        clearToken()
    }

    private fun clearToken() {
        oauthToken = null
        jwt = null
        userInfo = null
    }

    private fun getStorageName() = "${name}_$jwtResult"

    private fun checkToken(context: Context): Boolean {
        val prefs = context.getSharedPreferences(getStorageName(), Context.MODE_PRIVATE)
        if (prefs.contains(TOKEN_VALUE) && prefs.contains(TOKEN_EXPIRES)) {
            val token = YandexAuthToken(
                prefs.getString(TOKEN_VALUE, "")!!,
                prefs.getLong(TOKEN_EXPIRES, 0)
            )
            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                timeInMillis = prefs.getLong(TIME_STAMP, 0)
                add(Calendar.SECOND, token.expiresIn.toInt())
            }
            if (Calendar.getInstance(Locale.getDefault()) < calendar) {
                oauthToken = token
                if (prefs.contains(USER_INFO))
                    userInfo = json.decodeFromString(prefs.getString(USER_INFO, "")!!)
                if (prefs.contains(JWT))
                    jwt = prefs.getString(JWT, "")?.trimEnd('\n')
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
            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor { chain: Interceptor.Chain ->
                    val request = chain.request().newBuilder()
                        .header("Authorization", "OAuth ${oauthToken?.value}")
                        .header("format", "json")
                        .build()
                    val response = chain.proceed(request)

                    Log.d("responseJson", response.body?.readString() ?: "")
                    if (!response.isSuccessful) {
                        CrashesHelper.logError(response, "ReceiptInfoService -> Interceptor")
                    }
                    response
                }
                .build()
            val retrofit = Retrofit.Builder()
                .baseUrl("https://login.yandex.ru")
                .client(okHttpClient)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
            val service = retrofit.create(YandexApi::class.java)
            userInfo = service.getInfo()
            jwt = sdk.getJwt(oauthToken!!).trimEnd('\n')

            return true
        } catch (ex: Exception) {
            clearToken()
            CrashesHelper.logError(ex, "YAL.doSigninInternal")
            return false
        }
    }

    private fun saveToken(context: Context) {
        val prefs = context.getSharedPreferences(getStorageName(), Context.MODE_PRIVATE)
        prefs.edit {
            putString(TOKEN_VALUE, oauthToken!!.value)
            putLong(TOKEN_EXPIRES, oauthToken!!.expiresIn)
            putLong(TIME_STAMP, Calendar.getInstance(Locale.getDefault()).timeInMillis)
            if (userInfo != null)
                putString(USER_INFO, json.encodeToString(userInfo!!))
            if (!jwt.isNullOrEmpty())
                putString(JWT, jwt)
        }
    }

    companion object {
        private const val TOKEN_VALUE = "yandex_auth_token_value"
        private const val TOKEN_EXPIRES = "yandex_auth_token_expires"
        private const val TIME_STAMP = "yandex_auth_time_stamp"
        private const val USER_INFO = "yandex_auth_user_into"
        private const val JWT = "yandex_auth_jwt"
    }
}
