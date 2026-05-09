package ru.alexeystarchikov.moneywallet.cloud

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthenticationProvider
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState

/**
 * Common wrapper to authenticate for database backup
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GenericCloudStorageALWrapperImpl(
    private val preferenceAccessor: DatabasePreferenceAccessor,
    authLayerWrappers: List<CloudStorageAuthenticationProvider>
) : AuthLayerWrapper {
    private val wrappers: Map<CloudStorageAuthProvider, AuthLayerWrapper> =
        authLayerWrappers.associateBy { it.storageProvider }
    private lateinit var _wrapper: AuthLayerWrapper

    override val state: Flow<AuthState> =
        preferenceAccessor.autoBackupAuthProviderFlow.flatMapLatest {
            val wrapper = wrappers[it]!!
            wrapper.state
        }
    override val currentState: AuthState
        get() = _wrapper.currentState
    override val authHeader: String
        get() = _wrapper.authHeader
    override val userId: String
        get() = _wrapper.userId

    override suspend fun initialize(canUseInteractiveFlow: Boolean): Boolean {
        _wrapper = wrappers[preferenceAccessor.autoBackupAuthProviderFlow.first()]!!
        return _wrapper.initialize(canUseInteractiveFlow)
    }

    override suspend fun initialize(): Boolean {
        _wrapper = wrappers[preferenceAccessor.autoBackupAuthProviderFlow.first()]!!
        return _wrapper.initialize()
    }

    override fun signOut(): Flow<Boolean> = _wrapper.signOut()

    init {
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            preferenceAccessor.autoBackupAuthProviderFlow.collect {
                Log.d("", "GenericCloudStorageALWrapperImpl.autoBackupAuthProviderFlow: $it")
                _wrapper = wrappers[it]!!
            }
        }
    }
}
