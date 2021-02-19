package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import com.microsoft.identity.client.*
import com.microsoft.identity.client.exception.MsalException
import com.microsoft.identity.client.exception.MsalUiRequiredException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthWrapper
import java.util.*

class AuthWrapperImpl : AuthWrapper {
    private val _state = MutableStateFlow(AuthState.Unknown)
    private val scopes = arrayOf("api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Sync", "api://30f8b66a-50e7-4c81-8090-ff3d2fd0b960/Purchases")
    private val tenant = "common"//"7c04df0e-c4b8-4960-a04f-18bdddabbc4b"
    private val authority = "https://login.microsoftonline.com/$tenant"
    private var msalApp: ISingleAccountPublicClientApplication? = null
    private var _token: String = ""
    private val states = Stack<AuthState>().apply {
        push(AuthState.Unknown)
    }

    override val state: StateFlow<AuthState>
        get() = _state.asStateFlow()

    override val token: String
        get() = _token

    override fun initialize(activity: Activity, canUseInteractiveFlow: Boolean) {
        if (states.peek() == AuthState.Unknown) {
            updateState(AuthState.GettingApp)
            PublicClientApplication.createSingleAccountPublicClientApplication(
                    activity,
                    R.raw.auth_config_single_account,
                    getAppCreatedListener(activity, canUseInteractiveFlow))
        }
    }

    override fun signOut() {
        if (msalApp == null)
            return

        updateState(AuthState.SigningOut)
        msalApp?.signOut(signOutListener)
    }

    private fun getAppCreatedListener(activity: Activity, canUseInteractiveFlow: Boolean): IPublicClientApplication.ISingleAccountApplicationCreatedListener =
            object : IPublicClientApplication.ISingleAccountApplicationCreatedListener {
                override fun onCreated(app: ISingleAccountPublicClientApplication) {
                    msalApp = app
                    commitState(AuthState.GotApp)
                    updateState(AuthState.GettingAccount)
                    msalApp?.getCurrentAccountAsync(getCurrentAccountListener(activity, canUseInteractiveFlow))
                }

                override fun onError(exception: MsalException) {
                    exception.log()
                    revertState()
                    //error("Error while trying to sign-in\n${exception.message}")
                }
            }

    private fun getCurrentAccountListener(activity: Activity, canUseInteractiveFlow: Boolean): ISingleAccountPublicClientApplication.CurrentAccountCallback =
            object : ISingleAccountPublicClientApplication.CurrentAccountCallback {
                override fun onAccountLoaded(account: IAccount?) {
                    commitState(AuthState.GotAccount)
                    if (account == null) {
                        if (canUseInteractiveFlow) {
                            updateState(AuthState.SingingIn)
                            msalApp?.signIn(activity, null, scopes, authenticationListener)
                        } else {
                            updateState(AuthState.NeedToSignIn)
                        }
                    } else {
                        updateState(AuthState.GettingTokenSilently)
                        msalApp?.acquireTokenSilentAsync(scopes, authority, getSilentTokenListener(activity, canUseInteractiveFlow))
                    }
                }

                override fun onAccountChanged(priorAccount: IAccount?, currentAccount: IAccount?) {
                    commitState(AuthState.GotAccount)
                    if (currentAccount == null) {
                        if (canUseInteractiveFlow) {
                            updateState(AuthState.SingingIn)
                            msalApp?.signIn(activity, null, scopes, authenticationListener)
                        } else {
                            updateState(AuthState.NeedToSignIn)
                        }
                    } else {
                        updateState(AuthState.GettingTokenSilently)
                        msalApp?.acquireTokenSilentAsync(scopes, authority, getSilentTokenListener(activity, canUseInteractiveFlow))
                    }
                }

                override fun onError(excepion: MsalException) {
                    excepion.log()
                    revertState()
//                error("Error while loading account")
                }
            }

    private fun getSilentTokenListener(activity: Activity, canUseInteractiveFlow: Boolean): SilentAuthenticationCallback =
            object : SilentAuthenticationCallback {
                override fun onSuccess(authenticationResult: IAuthenticationResult) {
                    _token = authenticationResult.accessToken
                    commitState(AuthState.SignedIn)
                }

                override fun onError(exception: MsalException) {
                    if (exception is MsalUiRequiredException) {
                        commitState(AuthState.NeedToSignIn)
                        if (canUseInteractiveFlow) {
                            updateState(AuthState.SingingIn)
                            msalApp?.signIn(activity, null, scopes, authenticationListener)
                        }
                    } else {
                        exception.log()
                        revertState()
                    }
                }
            }

    private val authenticationListener: AuthenticationCallback
        get() = object : AuthenticationCallback {
            override fun onSuccess(authenticationResult: IAuthenticationResult) {
                _token = authenticationResult.accessToken
                commitState(AuthState.SingingIn)
            }

            override fun onError(exception: MsalException) {
                exception.log()
//                error("Sign-in error\n${exception.message}")
                revertState()
            }

            override fun onCancel() {
                revertState()
                commitState(AuthState.Unknown)
            }
        }

    private val signOutListener: ISingleAccountPublicClientApplication.SignOutCallback
        get() = object : ISingleAccountPublicClientApplication.SignOutCallback {
            override fun onSignOut() {
                msalApp = null
                _token = ""
                commitState(AuthState.SignedOut)
            }

            override fun onError(exception: MsalException) {
                exception.log()
                revertState()
//                error("Sign-out error\n${exception.message}")
            }
        }

    private fun updateState(value: AuthState) {
        states.push(value)
        _state.value = value
    }

    private fun commitState(value: AuthState) {
        // Removing prev state (it is intermediate)
        states.pop()
        // Updating current state
        states.push(value)
        while (states.size > 2)
            states.removeAt(0)
        _state.value = value
    }

    private fun revertState() {
        states.pop()
        _state.value = states.peek()
    }

    private fun MsalException.log() {
        val properties = hashMapOf<String, String>(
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
