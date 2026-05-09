package ru.alexeystarchikov.moneywallet.synchroniation.data.service

import MSAL.MSALAccount
import MSAL.MSALErrorDomain
import MSAL.MSALErrorInteractionRequired
import MSAL.MSALErrorInternal
import MSAL.MSALInteractiveTokenParameters
import MSAL.MSALInternalErrorCodeKey
import MSAL.MSALPublicClientApplication
import MSAL.MSALPublicClientApplicationConfig
import MSAL.MSALResult
import MSAL.MSALSilentTokenParameters
import MSAL.MSALWebviewParameters
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toKotlinInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import me.kosert.flowbus.GlobalBus
import platform.Foundation.NSError
import platform.UIKit.UIApplication
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthenticationProvider
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.data.service.AuthLayerBase
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalForeignApi::class, ExperimentalEncodingApi::class, BetaInteropApi::class)
class IOSMSALWrapperImpl(
    name: String,
    scopes: Array<String>,
    timeService: TimeService,
    private val crashLogger: CrashLogger
) : AuthLayerBase(name, scopes, timeService), SynchronizationAuthenticationProvider,
    CloudStorageAuthenticationProvider {
    private var msalApp: MSALPublicClientApplication? = null
    private var authenticationResult: MSALResult? = null

    override val syncProvider: SyncAuthProvider
        get() = SyncAuthProvider.Microsoft

    override val storageProvider: CloudStorageAuthProvider
        get() = CloudStorageAuthProvider.Microsoft

    override val authHeader: String
        get() = authenticationResult?.accessToken?.let { "Bearer $it" } ?: ""

    override val userId: String
        get() = authenticationResult?.getUserId()?.trim('"') ?: ""// Not Signed-In

    override suspend fun doSignin(canUseInteractiveFlow: Boolean) {
        updateState(AuthState.GettingApp)
        val config =
            MSALPublicClientApplicationConfig(clientId = BuildKonfig.MSAL_CLIENT_ID)
        config.cacheConfig.keychainSharingGroup = "ru.alexeystarchikov.moneywallet"

        memScoped {
            val errorPointer: CPointer<ObjCObjectVar<NSError?>> =
                alloc<ObjCObjectVar<NSError?>>().ptr
            msalApp = MSALPublicClientApplication(config, errorPointer)
            val error = errorPointer.pointed.value
            Log.d("", "MSALPublicClientApplication ctor error $error")
            if (error != null) {
                if (error.domain == MSALErrorDomain && error.code == MSALErrorInternal) {
                    GlobalBus.post(ShowSnackbarMessageEvent(error.localizedDescription + "\nGet app error: ${error.userInfo[MSALInternalErrorCodeKey]?.toString()}"))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                } else {
                    GlobalBus.post(ShowSnackbarMessageEvent(error.localizedDescription))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                }
                resetState()
                return
            }
        }

        commitState(AuthState.GotApp)
        updateState(AuthState.GettingAccount)
        val account: MSALAccount?
        memScoped {
            val errorPointer: CPointer<ObjCObjectVar<NSError?>> =
                alloc<ObjCObjectVar<NSError?>>().ptr
            val accounts = msalApp?.allAccounts(errorPointer)
            val error = errorPointer.pointed.value
            Log.d("", "allAccounts error $error")
            if (error != null) {
                if (error.domain == MSALErrorDomain && error.code == MSALErrorInternal) {
                    GlobalBus.post(ShowSnackbarMessageEvent(error.localizedDescription + "\nGet account error: ${error.userInfo[MSALInternalErrorCodeKey]?.toString()}"))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                } else {
                    GlobalBus.post(ShowSnackbarMessageEvent(error.localizedDescription))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                }
                resetState()
                return
            }
            account = accounts?.firstOrNull() as? MSALAccount
        }
        commitState(AuthState.GotAccount)

        if (account == null && !canUseInteractiveFlow) {
            updateState(AuthState.NeedToSignIn)
        } else if (account == null) {
            updateState(AuthState.SigningIn)
            try {
                val webviewParameters =
                    MSALWebviewParameters(authPresentationViewController = UIApplication.sharedApplication.keyWindow!!.rootViewController!!)
                val interactiveParameters = MSALInteractiveTokenParameters(
                    scopes = scopes.toList(),
                    webviewParameters = webviewParameters
                )
                msalApp?.acquireTokenWithParameters(
                    parameters = interactiveParameters,
                    completionBlock = { result, error ->
                        if (error != null) {
                            Log.e("", "MSAL: Interactive sign-in error: $error")
                            if (error.domain == MSALErrorDomain && error.code == MSALErrorInternal) {
                                GlobalBus.post(ShowSnackbarMessageEvent(error.localizedDescription + "\nInteractive sign-in error: ${error.userInfo[MSALInternalErrorCodeKey]?.toString()}"))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                            } else {
                                GlobalBus.post(ShowSnackbarMessageEvent(error.localizedDescription))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                            }
                            resetState()
                        } else {
                            authenticationResult = result
                            if (authenticationResult != null) {
                                commitState(AuthState.SignedIn)
                                Log.d("IOSMSALWrapperImpl", "Launching token refresh worker")
                                scheduleBackupTokenRefreshFunction()
                            } else {
                                resetState()
                            }
                        }
                    }
                )
            } catch (ex: Throwable) {
                crashLogger.logError(ex, "IOSMSALWrapperImpl.doSignin->Interactive")
                resetState()
            }
        } else {
            updateState(AuthState.GettingTokenSilently)
            try {
                val silentParameter =
                    MSALSilentTokenParameters(scopes = scopes.toList(), account = account)
                msalApp?.acquireTokenSilentWithParameters(
                    parameters = silentParameter,
                    completionBlock = { silentResult, silentError ->
                        if (silentError != null) {
                            Log.e("", "MSAL: Silent sign-in error: $silentError")
                            if (silentError.domain == MSALErrorDomain && silentError.code == MSALErrorInteractionRequired) {
                                val webviewParameters =
                                    MSALWebviewParameters(authPresentationViewController = UIApplication.sharedApplication.keyWindow!!.rootViewController!!)
                                val interactiveParameters = MSALInteractiveTokenParameters(
                                    scopes = scopes.toList(),
                                    webviewParameters = webviewParameters
                                )
                                msalApp?.acquireTokenWithParameters(
                                    parameters = interactiveParameters,
                                    completionBlock = { interactiveResult, interactiveError ->
                                        if (interactiveError != null) {
                                            Log.e(
                                                "",
                                                "MSAL: Interactive after silent sign-in error: $interactiveError"
                                            )
                                            GlobalBus.post(ShowSnackbarMessageEvent(interactiveError.localizedDescription + "\n[i] Try to sign-in again"))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                                            resetState()
                                        } else {
                                            authenticationResult = interactiveResult
                                            if (authenticationResult != null) {
                                                commitState(AuthState.SignedIn)
                                                Log.d(
                                                    "IOSMSALWrapperImpl",
                                                    "Launching token refresh worker"
                                                )
                                                scheduleBackupTokenRefreshFunction()
                                            } else {
                                                resetState()
                                            }
                                        }
                                    }
                                )
                            } else {
                                if (silentError.domain == MSALErrorDomain && silentError.code == MSALErrorInternal) {
                                    GlobalBus.post(ShowSnackbarMessageEvent(silentError.localizedDescription + "\nSilent sign-in error: ${silentError.userInfo[MSALInternalErrorCodeKey]?.toString()}"))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                                } else {
                                    GlobalBus.post(ShowSnackbarMessageEvent(silentError.localizedDescription + "\n[s] Try to sign-in again"))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                                }
                                resetState()
                            }
                        } else {
                            authenticationResult = silentResult
                            if (authenticationResult != null) {
                                commitState(AuthState.SignedIn)
                                Log.d("IOSMSALWrapperImpl", "Launching token refresh worker")
                                scheduleBackupTokenRefreshFunction()
                            } else {
                                resetState()
                            }
                        }
                    }
                )
            } catch (ex: Exception) {
                crashLogger.logError(
                    ex,
                    "IOSMSALWrapperImpl.doSignin->Silent(not MsalException)"
                )
                // Handle other exceptions accordingly
                resetState()
            }
        }
    }

    override suspend fun doSignin() {
        doSignin(false)
    }

    override fun signOut(): Flow<Boolean> {
        if (msalApp == null)
            return flowOf(false)

        updateState(AuthState.SigningOut)
        val channel = Channel<Boolean>()
        authenticationResult?.account?.let { account ->
            memScoped {
                val errorPointer: CPointer<ObjCObjectVar<NSError?>> =
                    alloc<ObjCObjectVar<NSError?>>().ptr
                msalApp?.removeAccount(account, errorPointer)
                val error = errorPointer.pointed.value
                if (error != null) {
                    Log.d("", "removeAccount error ${errorPointer.pointed.value}")
                    GlobalBus.post(ShowSnackbarMessageEvent(error.localizedDescription))// error.userInfo[MSALErrorDescriptionKey]?.toString() ?: error.localizedDescription))
                }
            }
        }
        commitState(AuthState.SignedOut)
        Log.d("IOSMSALWrapperImpl", "Stopping token refresh worker")
        cancelBackupTokenRefreshFunction()
        return channel.consumeAsFlow()
    }

    override suspend fun getTokenExpiration(): LocalDateTime? =
        authenticationResult?.expiresOn?.toKotlinInstant()
            ?.toLocalDateTime(TimeZone.currentSystemDefault())

    override suspend fun onTokenExpired() {
        authenticationResult = null
    }

    private fun MSALResult.getUserId(): String {
        val parts = (this.idToken ?: "").split('.')
        val payloadToDecode = parts[1].trim()
        val decodedBytes =
            Base64.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(payloadToDecode)
        val payload = decodedBytes.decodeToString()
        val jsonObject = Json.decodeFromString<JsonObject>(payload)
        return jsonObject["sub"].toString()
    }
}
