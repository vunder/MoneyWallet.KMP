package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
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
    override val state: Flow<AuthState> =
        syncPreferenceAccessor.authProviderFlow.flatMapLatest { getWrapper().state }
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

    private fun getWrapper() = runBlocking {
        if (syncPreferenceAccessor.authProviderFlow.first() == AuthProvider.Microsoft)
            msalWrapper
        else
            yalWrapper
    }
}
