package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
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
        _authProviderFlow.flatMapLatest { getWrapper().state }
    override val currentState: AuthState
        get() = getWrapper().currentState
    override val authHeader: String
        get() = getWrapper().authHeader
    override val userId: String
        get() = getWrapper().userId

    override fun initialize(activity: Activity, canUseInteractiveFlow: Boolean): Boolean =
        getWrapper().initialize(activity, canUseInteractiveFlow)

    override fun initialize(context: Context): Boolean = getWrapper().initialize(context)

    override fun signOut(): Flow<Boolean> = getWrapper().signOut()

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key == AUTH_PROVIDER) {
            val authProvider = AuthProvider.valueOf(
                sharedPreferences?.getString(
                    AUTH_PROVIDER,
                    DEFAULT_AUTH_PROVIDER
                ) ?: DEFAULT_AUTH_PROVIDER
            )
            _authProviderFlow.update { authProvider }
        }
    }

    private fun getWrapper() = if (_authProviderFlow.value == AuthProvider.Microsoft)
        msalWrapper
    else
        yalWrapper

    init {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.registerOnSharedPreferenceChangeListener(this)
        val authProvider = AuthProvider.valueOf(
            prefs.getString(AUTH_PROVIDER, DEFAULT_AUTH_PROVIDER) ?: DEFAULT_AUTH_PROVIDER
        )
        _authProviderFlow.update { authProvider }
    }

    companion object {
        //        const val PREFERENCES_NAME = "SYNC_SETTINGS"
        const val AUTH_PROVIDER = "auth_provider"
        val DEFAULT_AUTH_PROVIDER = AuthProvider.Microsoft.name
    }
}
