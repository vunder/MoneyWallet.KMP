package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState

/**
 * Common wrapper to authenticate to Synchronization
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GenericALWrapperImpl(
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val msalWrapper: AuthLayerWrapper,
    private val yalWrapper: AuthLayerWrapper
) : AuthLayerWrapper {
    private lateinit var _wrapper: AuthLayerWrapper

    override val state: Flow<AuthState> =
        syncPreferenceAccessor.authProviderFlow.flatMapLatest { _wrapper.state }
    override val currentState: AuthState
        get() = _wrapper.currentState
    override val authHeader: String
        get() = _wrapper.authHeader
    override val userId: String
        get() = _wrapper.userId

    override fun initialize(activity: Activity, canUseInteractiveFlow: Boolean): Boolean =
        _wrapper.initialize(activity, canUseInteractiveFlow)

    override fun initialize(context: Context): Boolean = _wrapper.initialize(context)

    override fun signOut(): Flow<Boolean> = _wrapper.signOut()

    init {
        runBlocking {
            _wrapper =
                if (syncPreferenceAccessor.authProviderFlow.first() == AuthProvider.Microsoft)
                    msalWrapper
                else
                    yalWrapper
        }
        CoroutineScope(Dispatchers.IO).launch {
            syncPreferenceAccessor.authProviderFlow.collect {
                _wrapper = if (it == AuthProvider.Microsoft)
                    msalWrapper
                else
                    yalWrapper
            }
        }
    }
}
