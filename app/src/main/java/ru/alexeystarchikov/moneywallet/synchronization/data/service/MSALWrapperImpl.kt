package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import android.util.Log
import com.microsoft.identity.client.*
import com.microsoft.identity.client.exception.MsalException
import com.microsoft.identity.client.exception.MsalUiRequiredException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import java.util.*

class MSALWrapperImpl(
    private val name: String,
    private val scopes: Array<String>
) : MSALWrapper {
    private var _currentState = AuthState.None
    private val _state = MutableStateFlow(_currentState)
    private val tenant = "common"//"7c04df0e-c4b8-4960-a04f-18bdddabbc4b"
    private val authority = "https://login.microsoftonline.com/$tenant"
    private var msalApp: ISingleAccountPublicClientApplication? = null
    private var authenticationResult: IAuthenticationResult? = null
    private val states = Stack<AuthState>().apply {
        push(AuthState.None)
    }

    override val state: StateFlow<AuthState>
        get() = _state.asStateFlow()

    override val currentState: AuthState
        get() = _currentState

    override val authHeader: String
        get() = authenticationResult?.authorizationHeader ?: ""

    override val userId: String
        get() = authenticationResult?.account?.claims?.get("sub")?.toString() ?: "<Not Signed-In>"

    override fun initialize(activity: Activity, canUseInteractiveFlow: Boolean): Boolean {
        checkTokenExpiration()
        if (states.peek() <= AuthState.WaitingToStart || states.peek() == AuthState.NeedToSignIn || states.peek() == AuthState.SignedOut) {
            updateState(AuthState.GettingApp)
            PublicClientApplication.createSingleAccountPublicClientApplication(
                activity,
                R.raw.auth_config_single_account,
                getAppCreatedListener(activity, canUseInteractiveFlow)
            )
        }
        return states.peek() == AuthState.SignedIn
    }

    override fun initialize(context: Context): Boolean {
        checkTokenExpiration()
        if (states.peek() <= AuthState.WaitingToStart || states.peek() == AuthState.NeedToSignIn || states.peek() == AuthState.SignedOut) {
            updateState(AuthState.GettingApp)
            PublicClientApplication.createSingleAccountPublicClientApplication(
                context,
                R.raw.auth_config_single_account,
                getAppCreatedListener()
            )
        }
        return states.peek() == AuthState.SignedIn
    }

    override fun signOut(): Flow<Boolean> {
        if (msalApp == null)
            return flow { emit(false) }

        updateState(AuthState.SigningOut)
        val channel = Channel<Boolean>()
        msalApp?.signOut(getSignOutListener(channel))
        return channel.consumeAsFlow()
    }

    private fun checkTokenExpiration() {
        val expired = authenticationResult?.expiresOn
        if (authenticationResult != null &&
            (expired == null || Calendar.getInstance(Locale.getDefault()).time.after(expired))
        ) {
            authenticationResult = null
            restartState()
        }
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
                    if (exception.errorCode != "device_network_not_available" && exception.errorCode != "io_error")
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
                } else if (exception.errorCode != "auth_cancelled_by_sdk") {
                    exception.log("MSALWrapperImpl.authenticationListener.onError")
                }
                resetState()
            }

            override fun onCancel() {
//                CrashesHelper.d("getSilentTokenListener.onCancel", "onCancel")
                resetState()
            }
        }

    private fun getSignOutListener(channel: Channel<Boolean>): ISingleAccountPublicClientApplication.SignOutCallback =
        object : ISingleAccountPublicClientApplication.SignOutCallback {
            override fun onSignOut() {
                msalApp = null
                authenticationResult = null
                commitState(AuthState.SignedOut)
                channel.trySend(true)
            }

            override fun onError(exception: MsalException) {
                if (exception.errorCode != "no_current_account")
                    exception.log("MSALWrapperImpl.getSignOutListener.onError")
                revertState()
                channel.trySend(false)
            }
        }

    private fun updateState(value: AuthState) {
        states.push(value)
        _currentState = value
        _state.update { _currentState }
    }

    private fun commitState(value: AuthState) {
        // Removing prev state (it is intermediate)
        states.pop()
        // Updating current state
        states.push(value)
        while (states.size > 2)
            states.removeAt(0)
        _currentState = value
        _state.update { _currentState }
    }

    private fun revertState() {
        states.pop()
        _currentState = states.peek()
        _state.update { _currentState }
    }

    private fun resetState() {
        states.clear()
        _currentState = AuthState.WaitingToStart
        states.push(_currentState)
        _state.update { _currentState }
    }

    private fun restartState() {
        states.clear()
        _currentState = AuthState.None
        states.push(_currentState)
        _state.update { _currentState }
    }

    private fun MsalException.log(source: String) {
        val properties = hashMapOf<String, String>(
            "ComponentName" to name,
            "source" to source,
            "exceptionClassName" to this::class.java.name,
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
        CrashesHelper.logError(this, properties)
    }
}
