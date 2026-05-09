package ru.alexeystarchikov.moneywallet.synchroniation.data.service

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readBytes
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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import me.kosert.flowbus.GlobalBus
import platform.AuthenticationServices.ASAuthorization
import platform.AuthenticationServices.ASAuthorizationAppleIDCredential
import platform.AuthenticationServices.ASAuthorizationAppleIDProvider
import platform.AuthenticationServices.ASAuthorizationController
import platform.AuthenticationServices.ASAuthorizationControllerDelegateProtocol
import platform.AuthenticationServices.ASAuthorizationControllerPresentationContextProvidingProtocol
import platform.AuthenticationServices.ASAuthorizationScopeEmail
import platform.AuthenticationServices.ASAuthorizationScopeFullName
import platform.Foundation.NSError
import platform.UIKit.UIApplication
import platform.UIKit.UIWindow
import platform.darwin.NSObject
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.data.service.AuthLayerBase
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Instant

@OptIn(ExperimentalForeignApi::class, ExperimentalEncodingApi::class, BetaInteropApi::class)
class IOSAppleWrapperImpl(
    timeService: TimeService,
    dataStoreFactory: DataStoreFactory,
    private val crashLogger: CrashLogger
) : AuthLayerBase("sync-apple", emptyArray(), timeService),
    SynchronizationAuthenticationProvider {

    private var identityToken: String? = null
    private var storedUserId: String? = null
    private var delegate: AppleSignInDelegate? =
        null // strong ref to prevent GC before callback fires
    private val _preferences = dataStoreFactory.create("apple_auth")

    override val syncProvider: SyncAuthProvider
        get() = SyncAuthProvider.Apple

    override val authHeader: String
        get() = identityToken?.let { "Bearer $it" } ?: ""

    override val userId: String
        get() = storedUserId ?: ""

    override suspend fun doSignin(canUseInteractiveFlow: Boolean) {
        if (identityToken != null) {
            updateState(AuthState.GettingTokenSilently)
            commitState(AuthState.SignedIn)
            return
        }

        if (!canUseInteractiveFlow) {
            updateState(AuthState.NeedToSignIn)
            return
        }

        updateState(AuthState.SigningIn)
        try {
            val request = ASAuthorizationAppleIDProvider().createRequest()
            request.requestedScopes =
                listOf(ASAuthorizationScopeEmail, ASAuthorizationScopeFullName)

            val controller = ASAuthorizationController(authorizationRequests = listOf(request))
            delegate = AppleSignInDelegate(
                onSuccess = { appleUserId, token ->
                    storedUserId = appleUserId
                    identityToken = token
                    Log.d("doSignin", "token=$token")
                    CoroutineScope(Dispatchers.IO).launch {
                        saveCredentials(appleUserId, token)
                    }
                    commitState(AuthState.SignedIn)
                },
                onError = { error ->
                    Log.e(TAG, "Apple Sign-In error: $error")
                    if (error != null) GlobalBus.post(ShowSnackbarMessageEvent(error.localizedDescription))
                    resetState()
                }
            )
            controller.delegate = delegate
            controller.presentationContextProvider = ApplePresentationContextProvider()
            controller.performRequests()
        } catch (ex: Throwable) {
            crashLogger.logError(ex, "IOSAppleWrapperImpl.doSignin")
            resetState()
        }
    }

    override suspend fun doSignin() {
        doSignin(false)
    }

    override suspend fun getTokenExpiration(): LocalDateTime? {
        val token = identityToken ?: run {
            val savedToken = _preferences.data.map { it[IDENTITY_TOKEN] ?: "" }.first()
            val savedUser = _preferences.data.map { it[USER_ID] ?: "" }.first()
            if (savedToken.isNotBlank()) {
                identityToken = savedToken
                storedUserId = savedUser.ifBlank { null }
                savedToken
            } else {
                return null
            }
        }
        return parseJwtExpiration(token)
    }

    override suspend fun onTokenExpired() {
        identityToken = null
        _preferences.edit { it.clear() }
    }

    override fun signOut(): Flow<Boolean> = flow {
        updateState(AuthState.SigningOut)
        onTokenExpired()
        storedUserId = null
        commitState(AuthState.SignedOut)
        emit(true)
    }

    private suspend fun saveCredentials(appleUserId: String, token: String) {
        _preferences.edit {
            it[USER_ID] = appleUserId
            it[IDENTITY_TOKEN] = token
        }
    }

    private fun parseJwtExpiration(token: String): LocalDateTime? {
        return try {
            val parts = token.split('.')
            if (parts.size < 2) return null
            val decodedBytes =
                Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[1])
            val payload = decodedBytes.decodeToString()
            val jsonObject = Json.decodeFromString<JsonObject>(payload)
            val exp = jsonObject["exp"]?.toString()?.toLongOrNull() ?: return null
            Instant.fromEpochSeconds(exp).toLocalDateTime(TimeZone.currentSystemDefault())
        } catch (ex: Throwable) {
            crashLogger.logError(ex, "IOSAppleWrapperImpl.parseJwtExpiration")
            null
        }
    }

    private companion object {
        const val TAG = "IOSAppleWrapperImpl"
        val USER_ID = stringPreferencesKey("apple_auth_user_id")
        val IDENTITY_TOKEN = stringPreferencesKey("apple_auth_identity_token")
    }
}

@OptIn(ExperimentalForeignApi::class)
private class AppleSignInDelegate(
    private val onSuccess: (userId: String, identityToken: String) -> Unit,
    private val onError: (NSError?) -> Unit
) : NSObject(), ASAuthorizationControllerDelegateProtocol {

    override fun authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithAuthorization: ASAuthorization
    ) {
        val credential =
            didCompleteWithAuthorization.credential as? ASAuthorizationAppleIDCredential
        if (credential != null) {
            val token = credential.identityToken?.let { data ->
                data.bytes?.readBytes(data.length.toInt())?.decodeToString()
            }
            if (token != null) {
                onSuccess(credential.user, token)
            } else {
                onError(null)
            }
        } else {
            onError(null)
        }
    }

    override fun authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithError: NSError
    ) {
        onError(didCompleteWithError)
    }
}

private class ApplePresentationContextProvider : NSObject(),
    ASAuthorizationControllerPresentationContextProvidingProtocol {

    override fun presentationAnchorForAuthorizationController(
        controller: ASAuthorizationController
    ): UIWindow {
        return UIApplication.sharedApplication.keyWindow!!
    }
}
