package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AppCompatActivity
import androidx.preference.PreferenceManager
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.yandex.authsdk.YandexAuthLoginOptions
import com.yandex.authsdk.YandexAuthOptions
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
    scopes: Array<String>
) : AuthLayerBase("SyncYALWrapper", scopes) {
    private var jwt: String? = null
    private var userInfo: YandexUserInfo? = null
    private var oauthToken: YandexAuthToken? = null

    override val authHeader: String
        get() = if (jwt.isNullOrBlank()) "" else "Bearer $jwt"

    override val userId: String
        get() = userInfo?.psuid ?: "" // Not Signed-In

    class YandexAuthContract(
        private val scopes: Set<String>
    ) : ActivityResultContract<Boolean, YandexAuthToken?>() {
        private lateinit var mSdk: YandexAuthSdk

        fun getJwt(token: YandexAuthToken) = mSdk.getJwt(token).trimIndent()

        override fun createIntent(context: Context, input: Boolean): Intent {
            mSdk = YandexAuthSdk(
                context,
                YandexAuthOptions(context, true)
            )
            val loginOptionsBuilder: YandexAuthLoginOptions.Builder =
                YandexAuthLoginOptions.Builder()
                    .setLoginType(LoginType.NATIVE)
                    .setForceConfirm(input)
//                    .setUid(input)
                    .setRequiredScopes(scopes)
            return mSdk.createLoginIntent(loginOptionsBuilder.build())
        }

        override fun parseResult(resultCode: Int, intent: Intent?): YandexAuthToken? {
            if (resultCode != Activity.RESULT_OK) {
                return null
            }
            return mSdk.extractToken(resultCode, intent)
        }
    }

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
            if (doSigninInternal(activity, false)) {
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
        if (context !is AppCompatActivity) {
            updateState(AuthState.NeedToSignIn)
            return
        }

        CoroutineScope(Dispatchers.Default).launch {
            if (doSigninInternal(context, false)) {
                saveToken(context)
                updateState(AuthState.SignedIn)
            } else {
                resetState()
            }
        }
    }

    override fun signOut(): Flow<Boolean> {
        if (oauthToken == null)
            return flowOf(false)

        updateState(AuthState.SigningOut)
        clearToken()
        updateState(AuthState.SignedOut)
//        val channel = Channel<Boolean>()
//        msalApp?.signOut(getSignOutListener(channel))
//        return channel.consumeAsFlow()
        return flowOf(true)
    }

    override fun getTokenExpiration(): Date? {
        if (oauthToken != null) {
            return Calendar.getInstance(Locale.getDefault()).apply {
                add(Calendar.SECOND, oauthToken!!.expiresIn().toInt())
            }.time
        }
        return null
    }

    override fun onTokenExpired(context: Context) {
        if (oauthToken != null)
            PreferenceManager.getDefaultSharedPreferences(context)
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

    private fun checkToken(context: Context): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        if (prefs.contains(TOKEN_VALUE) && prefs.contains(TOKEN_EXPIRES)) {
            val token = YandexAuthToken(
                prefs.getString(TOKEN_VALUE, "")!!,
                prefs.getLong(TOKEN_EXPIRES, 0)
            )
            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                timeInMillis = prefs.getLong(TIME_STAMP, 0)
                add(Calendar.SECOND, token.expiresIn().toInt())
            }
            if (Calendar.getInstance(Locale.getDefault()) < calendar) {
                oauthToken = token
                userInfo = json.decodeFromString(prefs.getString(USER_INFO, "")!!)
                jwt = prefs.getString(JWT, "")!!
                return true
            }
        }
        return false
    }

    private suspend fun doSigninInternal(
        activity: Activity,
        canUseInteractiveFlow: Boolean
    ): Boolean {
        val channel = Channel<YandexAuthToken?>()
        val yandexAuthContract = YandexAuthContract(emptySet())// scopes.toSet())
        val contract = (activity as AppCompatActivity).activityResultRegistry.register(
            "YandexAuthContract",
            yandexAuthContract
        ) { channel.trySend(it) }
        contract.launch(canUseInteractiveFlow)
        oauthToken = channel.receive()
        contract.unregister()
        if (oauthToken == null) {
            resetState()
            return false
        }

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
            jwt = yandexAuthContract.getJwt(oauthToken!!)

            return true
        } catch (ex: Exception) {
            clearToken()
            CrashesHelper.logError(ex, "YAL.doSigninInternal")
            return false
        }
    }

    private fun saveToken(context: Context) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit()
            .putString(TOKEN_VALUE, oauthToken!!.value)
            .putLong(TOKEN_EXPIRES, oauthToken!!.expiresIn())
            .putLong(TIME_STAMP, Calendar.getInstance(Locale.getDefault()).timeInMillis)
            .putString(USER_INFO, json.encodeToString(userInfo!!))
            .putString(JWT, jwt)
            .apply()
    }

    companion object {
        private const val TOKEN_VALUE = "yandex_auth_token_value"
        private const val TOKEN_EXPIRES = "yandex_auth_token_expires"
        private const val TIME_STAMP = "yandex_auth_time_stamp"
        private const val USER_INFO = "yandex_auth_user_into"
        private const val JWT = "yandex_auth_jwt"
    }
}
