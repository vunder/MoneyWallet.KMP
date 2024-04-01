package ru.alexeystarchikov.moneywallet.cloud

import android.app.Activity
import android.content.Context
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState

/**
 * Common wrapper to authenticate for database backup
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GenericCloudStorageALWrapperImpl(
    private val preferenceAccessor: DatabasePreferenceAccessor,
    private val msalWrapper: AuthLayerWrapper,
    private val yalWrapper: AuthLayerWrapper
) : AuthLayerWrapper {
    override val state: Flow<AuthState> =
        preferenceAccessor.autoBackupAuthProviderFlow.flatMapLatest { getWrapper().state }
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

    private fun getWrapper() = if (preferenceAccessor.autoBackupAuthProvider == AuthProvider.Microsoft)
        msalWrapper
    else
        yalWrapper
}
