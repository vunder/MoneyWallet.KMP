package ru.alexeystarchikov.moneywallet.cloud

import android.app.Activity
import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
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
    private lateinit var _wrapper: AuthLayerWrapper

    override val state: Flow<AuthState> =
        preferenceAccessor.autoBackupAuthProviderFlow.flatMapLatest { _wrapper.state }
    override val currentState: AuthState
        get() = _wrapper.currentState
    override val authHeader: String
        get() = _wrapper.authHeader
    override val userId: String
        get() = _wrapper.userId

    override suspend fun initialize(activity: Activity, canUseInteractiveFlow: Boolean): Boolean {
        _wrapper =
            if (preferenceAccessor.autoBackupAuthProviderFlow.first() == AuthProvider.Microsoft)
                msalWrapper
            else
                yalWrapper
        return _wrapper.initialize(activity, canUseInteractiveFlow)
    }

    override suspend fun initialize(context: Context): Boolean {
        _wrapper =
            if (preferenceAccessor.autoBackupAuthProviderFlow.first() == AuthProvider.Microsoft)
                msalWrapper
            else
                yalWrapper
        return _wrapper.initialize(context)
    }

    override fun signOut(): Flow<Boolean> = _wrapper.signOut()

    init {
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            preferenceAccessor.autoBackupAuthProviderFlow.collect {
                Log.d("", "GenericCloudStorageALWrapperImpl.autoBackupAuthProviderFlow: $it")
                _wrapper = if (it == AuthProvider.Microsoft)
                    msalWrapper
                else
                    yalWrapper
            }
        }
    }
}
