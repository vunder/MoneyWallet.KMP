package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import android.util.Log
import com.microsoft.identity.client.AcquireTokenSilentParameters
import com.microsoft.identity.client.AuthenticationCallback
import com.microsoft.identity.client.IAccount
import com.microsoft.identity.client.IAuthenticationResult
import com.microsoft.identity.client.IPublicClientApplication
import com.microsoft.identity.client.ISingleAccountPublicClientApplication
import com.microsoft.identity.client.PublicClientApplication
import com.microsoft.identity.client.SignInParameters
import com.microsoft.identity.client.SilentAuthenticationCallback
import com.microsoft.identity.client.exception.MsalException
import com.microsoft.identity.client.exception.MsalUiRequiredException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ru.alexeystarchikov.moneywallet.AndroidApp
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthenticationProvider
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SynchronizationAuthenticationProvider
import kotlin.time.Instant

class MSALWrapperImpl(
    name: String,
    scopes: Array<String>,
    timeService: TimeService,
    private val context: Context,
    private val crashLogger: CrashLogger
) : AuthLayerBase(name, scopes, timeService), SynchronizationAuthenticationProvider,
    CloudStorageAuthenticationProvider {
    private val tenant = "common"//"7c04df0e-c4b8-4960-a04f-18bdddabbc4b"
    private val authority = "https://login.microsoftonline.com/$tenant"
    private var msalApp: ISingleAccountPublicClientApplication? = null
    private var authenticationResult: IAuthenticationResult? = null

    override val syncProvider: SyncAuthProvider
        get() = SyncAuthProvider.Microsoft

    override val storageProvider: CloudStorageAuthProvider
        get() = CloudStorageAuthProvider.Microsoft

    override val authHeader: String
        get() = authenticationResult?.authorizationHeader ?: ""

    override val userId: String
        get() = authenticationResult?.account?.claims?.get("sub")?.toString() ?: ""// Not Signed-In

    override suspend fun doSignin(canUseInteractiveFlow: Boolean) {
        updateState(AuthState.GettingApp)
        val activity = (context as AndroidApp).activity!!
        PublicClientApplication.createSingleAccountPublicClientApplication(
            activity,
            R.raw.auth_config_single_account,
            getAppCreatedListener(activity, canUseInteractiveFlow)
        )
    }

    override suspend fun doSignin() {
        updateState(AuthState.GettingApp)
        PublicClientApplication.createSingleAccountPublicClientApplication(
            context,
            R.raw.auth_config_single_account,
            getAppCreatedListener()
        )
    }

    override fun signOut(): Flow<Boolean> {
        if (msalApp == null)
            return flowOf(false)

        updateState(AuthState.SigningOut)
        val channel = Channel<Boolean>()
        msalApp?.signOut(getSignOutListener(channel))
        return channel.consumeAsFlow()
    }

    override suspend fun getTokenExpiration(): LocalDateTime? =
        authenticationResult?.expiresOn?.time?.let { time ->
            Instant.fromEpochMilliseconds(time).toLocalDateTime(TimeZone.currentSystemDefault())
        }

    override suspend fun onTokenExpired() {
        authenticationResult = null
    }

    private fun signIn(activity: Activity) {
        updateState(AuthState.SigningIn)
        msalApp?.signIn(
            SignInParameters.builder()
                .withActivity(activity)
                .withScopes(scopes.toList())
                .withCallback(getAuthenticationListener(activity))
                .build()
        )
    }

    private fun getAppCreatedListener(
        activity: Activity? = null,
        canUseInteractiveFlow: Boolean = false
    ): IPublicClientApplication.ISingleAccountApplicationCreatedListener =
        object : IPublicClientApplication.ISingleAccountApplicationCreatedListener {
            override fun onCreated(app: ISingleAccountPublicClientApplication) {
                msalApp = app
                commitState(AuthState.GotApp)
                updateState(AuthState.GettingAccount)
                msalApp?.getCurrentAccountAsync(
                    getCurrentAccountListener(
                        activity,
                        canUseInteractiveFlow
                    )
                )
            }

            override fun onError(exception: MsalException) {
                exception.log("MSALWrapperImpl.getAppCreatedListener.onError")
                resetState()
            }
        }

    private fun getCurrentAccountListener(
        activity: Activity? = null,
        canUseInteractiveFlow: Boolean = false
    ): ISingleAccountPublicClientApplication.CurrentAccountCallback =
        object : ISingleAccountPublicClientApplication.CurrentAccountCallback {
            override fun onAccountLoaded(account: IAccount?) {
                commitState(AuthState.GotAccount)
                if (account == null) {
                    if (canUseInteractiveFlow && activity != null) {
                        signIn(activity)
                    } else {
                        updateState(AuthState.NeedToSignIn)
                    }
                } else {
                    updateState(AuthState.GettingTokenSilently)
                    msalApp?.acquireTokenSilentAsync(
                        AcquireTokenSilentParameters.Builder()
                            .withScopes(scopes.toList())
                            .fromAuthority(authority)
                            .forAccount(account)
                            .withCallback(getSilentTokenListener(activity, canUseInteractiveFlow))
                            .build()
                    )
                }
            }

            override fun onAccountChanged(priorAccount: IAccount?, currentAccount: IAccount?) {
                commitState(AuthState.GotAccount)
                if (currentAccount == null) {
                    if (canUseInteractiveFlow && activity != null) {
                        signIn(activity)
                    } else {
                        updateState(AuthState.NeedToSignIn)
                    }
                } else {
                    updateState(AuthState.GettingTokenSilently)
                    msalApp?.acquireTokenSilentAsync(
                        AcquireTokenSilentParameters.Builder()
                            .withScopes(scopes.toList())
                            .fromAuthority(authority)
                            .forAccount(currentAccount)
                            .withCallback(getSilentTokenListener(activity, canUseInteractiveFlow))
                            .build()
                    )
                }
            }

            override fun onError(exception: MsalException) {
                Log.d("sign-in", "getCurrentAccountListener.onError: ${exception.message}")
                if (exception.message != "timeout" && exception.errorCode != "io_error")
                    exception.log("MSALWrapperImpl.getCurrentAccountListener.onError")
                resetState()
            }
        }

    private fun getSilentTokenListener(
        activity: Activity? = null,
        canUseInteractiveFlow: Boolean = false
    ): SilentAuthenticationCallback =
        object : SilentAuthenticationCallback {
            override fun onSuccess(authenticationResult: IAuthenticationResult) {
                this@MSALWrapperImpl.authenticationResult = authenticationResult
                commitState(AuthState.SignedIn)
                Log.d("MSALWrapperImpl", "Launching token refresh worker")
                TokenRefreshWorker.launchPeriodically(context)
            }

            override fun onError(exception: MsalException) {
                if (exception is MsalUiRequiredException) {
                    commitState(AuthState.NeedToSignIn)
                    if (canUseInteractiveFlow && activity != null) {
                        signIn(activity)
                    } else {
                        resetState()
                    }
                } else if (exception.errorCode == "no_tokens_found" || exception.errorCode == "no_account_found") {
                    CoroutineScope(Dispatchers.IO + Job()).launch {
                        signOut().collect {
                            if (it && canUseInteractiveFlow && activity != null)
                                signIn(activity)
                            else
                                resetState()
                        }
                    }
                } else {
                    if (exception.allowToLog())
                        exception.log("MSALWrapperImpl.getSilentTokenListener.onError")
                    resetState()
                }
            }
        }

    private fun getAuthenticationListener(
        activity: Activity? = null
    ): AuthenticationCallback =
        object : AuthenticationCallback {
            override fun onSuccess(authenticationResult: IAuthenticationResult) {
                this@MSALWrapperImpl.authenticationResult = authenticationResult
                commitState(AuthState.SignedIn)
                Log.d("MSALWrapperImpl", "Launching token refresh worker")
                TokenRefreshWorker.launchPeriodically(context)
            }

            override fun onError(exception: MsalException) {
                if (exception.errorCode == "invalid_parameter") {
                    CoroutineScope(Dispatchers.IO + Job()).launch {
                        signOut().collect {
                            if (it && activity != null)
                                signIn(activity)
                            else
                                resetState()
                        }
                    }
                } else if (exception.allowToLog()) {
                    exception.log("MSALWrapperImpl.authenticationListener.onError")
                }
                resetState()
            }

            override fun onCancel() {
//                CrashesHelper.d("getSilentTokenListener.onCancel", "onCancel")
                resetState()
            }
        }

    private fun MsalException.allowToLog() = !listOf(
        "device_network_not_available",
        "io_error",
        "device_network_not_available_doze_mode"
    ).contains(errorCode)

    private fun getSignOutListener(channel: Channel<Boolean>): ISingleAccountPublicClientApplication.SignOutCallback =
        object : ISingleAccountPublicClientApplication.SignOutCallback {
            override fun onSignOut() {
                msalApp = null
                authenticationResult = null
                commitState(AuthState.SignedOut)
                channel.trySend(true)
                Log.d("MSALWrapperImpl", "Stopping token refresh worker")
                TokenRefreshWorker.cancel(context)
            }

            override fun onError(exception: MsalException) {
                if (exception.errorCode != "no_current_account")
                    exception.log("MSALWrapperImpl.getSignOutListener.onError")
                revertState()
                channel.trySend(false)
            }
        }

    private fun MsalException.log(source: String) {
        val properties = hashMapOf<String, String>(
            "ComponentName" to name,
            "source" to source,
            "exceptionClassName" to (this::class.simpleName ?: ""),
            "errorCode" to this.errorCode,
            "msg" to (this.message ?: ""),
            "speRing" to (this.speRing ?: ""),
            "refreshTokenAge" to (this.refreshTokenAge ?: ""),
            "cliTelemErrorCode" to (this.cliTelemErrorCode ?: ""),
            "cliTelemSubErrorCode" to (this.cliTelemSubErrorCode ?: ""),
            "correlationId" to (this.correlationId ?: ""),
            "exceptionName" to this.exceptionName
        )
        if (this is com.microsoft.identity.client.exception.MsalDeclinedScopeException) {
            properties["declinedScopes"] = this.declinedScopes.joinToString(",")
            properties["grantedScopes"] = this.grantedScopes.joinToString(",")
        }
        if (this is com.microsoft.identity.client.exception.MsalServiceException) {
            properties["httpStatusCode"] = this.httpStatusCode.toString()
        }
        if (this is com.microsoft.identity.client.exception.MsalIntuneAppProtectionPolicyRequiredException) {
            properties["accountUpn"] = this.accountUpn
            properties["accountUserId"] = this.accountUserId
            properties["authorityUrl"] = this.authorityUrl
            properties["tenantId"] = this.tenantId
        }
        if (this is com.microsoft.identity.client.exception.MsalArgumentException) {
            properties["operationName"] = this.operationName
            properties["argumentName"] = this.argumentName
        }
        crashLogger.logError(this, properties)
    }
}
