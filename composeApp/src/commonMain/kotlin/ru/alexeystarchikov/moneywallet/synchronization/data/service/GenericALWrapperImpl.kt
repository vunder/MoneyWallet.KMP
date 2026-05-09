package ru.alexeystarchikov.moneywallet.synchronization.data.service

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider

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
        syncPreferenceAccessor.authProviderFlow.flatMapLatest {
            val wrapper = if (it == SyncAuthProvider.Microsoft)
                msalWrapper
            else
                yalWrapper

            wrapper.state
        }
    override val currentState: AuthState
        get() = _wrapper.currentState
    override val authHeader: String
        get() = _wrapper.authHeader
    override val userId: String
        get() = _wrapper.userId

    override suspend fun initialize(canUseInteractiveFlow: Boolean): Boolean {
        _wrapper =
            if (syncPreferenceAccessor.authProviderFlow.first() == SyncAuthProvider.Microsoft)
                msalWrapper
            else
                yalWrapper
        return _wrapper.initialize(canUseInteractiveFlow)
    }

    override suspend fun initialize(): Boolean {
        _wrapper =
            if (syncPreferenceAccessor.authProviderFlow.first() == SyncAuthProvider.Microsoft)
                msalWrapper
            else
                yalWrapper
        return _wrapper.initialize()
    }

    override fun signOut(): Flow<Boolean> = _wrapper.signOut()

    init {
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            syncPreferenceAccessor.authProviderFlow.collect {
                _wrapper = if (it == SyncAuthProvider.Microsoft)
                    msalWrapper
                else
                    yalWrapper
            }
        }
    }
}
