package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState

/**
 * Common wrapper to authenticate to Synchronization
 */
class GenericALWrapperImpl(
    context: Context,
    private val msalWrapper: AuthLayerWrapper,
    private val yalWrapper: AuthLayerWrapper
) : AuthLayerWrapper, SharedPreferences.OnSharedPreferenceChangeListener {
    private val _authProviderFlow = MutableStateFlow(AuthProvider.Microsoft)

    override val state: Flow<AuthState> =
        _authProviderFlow.flatMapLatest {
            if (it == AuthProvider.Microsoft)
                msalWrapper.state
            else
                yalWrapper.state
        }
    override val currentState: AuthState =
        if (_authProviderFlow.value == AuthProvider.Microsoft)
            msalWrapper.currentState
        else
            yalWrapper.currentState
    override val authHeader: String =
        if (_authProviderFlow.value == AuthProvider.Microsoft)
            msalWrapper.authHeader
        else
            yalWrapper.authHeader
    override val userId: String =
        if (_authProviderFlow.value == AuthProvider.Microsoft)
            msalWrapper.userId
        else
            yalWrapper.userId

    override fun initialize(activity: Activity, canUseInteractiveFlow: Boolean): Boolean {
        return if (_authProviderFlow.value == AuthProvider.Microsoft)
            msalWrapper.initialize(activity, canUseInteractiveFlow)
        else
            yalWrapper.initialize(activity, canUseInteractiveFlow)
    }

    override fun initialize(context: Context): Boolean {
        return if (_authProviderFlow.value == AuthProvider.Microsoft)
            msalWrapper.initialize(context)
        else
            yalWrapper.initialize(context)
    }

    override fun signOut(): Flow<Boolean> {
        return if (_authProviderFlow.value == AuthProvider.Microsoft)
            msalWrapper.signOut()
        else
            yalWrapper.signOut()
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key == AUTH_PROVIDER) {
            val authProvider =
                AuthProvider.values()[sharedPreferences?.getInt(AUTH_PROVIDER, 0) ?: 0]
            _authProviderFlow.update { authProvider }
        }
    }

    init {
        val prefs = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(this)
        val authProvider = AuthProvider.values()[prefs.getInt(AUTH_PROVIDER, AuthProvider.Microsoft.ordinal)]
        _authProviderFlow.update { authProvider }
    }

    companion object {
        const val PREFERENCES_NAME = "SYNC_SETTINGS"
        const val AUTH_PROVIDER = "auth_provider"
    }
}
