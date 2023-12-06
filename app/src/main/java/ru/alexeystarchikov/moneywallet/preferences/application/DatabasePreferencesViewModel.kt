package ru.alexeystarchikov.moneywallet.preferences.application

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import javax.inject.Inject
import javax.inject.Named

enum class DaysEnum(val days: Int) {
    `1day`(1), `3days`(3), `7days`(7)
}

@HiltViewModel
class DatabasePreferencesViewModel @Inject constructor(
    private val preferenceAccessor: PreferenceAccessor,
    @Named("OneDrive")
    private val authenticator: AuthLayerWrapper,
    val database: MoneyWalletDatabase
) : ViewModel() {
    val autoBackup
        get() = preferenceAccessor.autoBackupFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.autoBackup
        )

    fun setAutoBackup(value: Boolean) {
        preferenceAccessor.autoBackup = value
    }

    val autoBackupPeriod
        get() = preferenceAccessor.autoBackupPeriodFlow
            .map { DaysEnum.valueOf(it) }
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                DaysEnum.valueOf(preferenceAccessor.autoBackupPeriod)
            )

    fun setAutoBackupPeriod(value: DaysEnum) {
        preferenceAccessor.autoBackupPeriod = value.name
    }

    suspend fun initOneDrive(activity: Activity): Boolean {
        val channel = Channel<Boolean>()
        authenticator.initialize(activity, true)
        CoroutineScope(Dispatchers.IO + Job()).launch {
            authenticator.state
                .filter { it.isDeterministic() }
                .map { it == AuthState.SignedIn }
                .take(1)
                .catch { channel.send(false) }
                .collect { channel.send(it) }
        }

        return channel.receive()
    }

    fun launchDatabaseBackup(context: Context) {
        BackupWorker.cancelAllSingle(context)
        BackupWorker.launchOnce(context, authenticator.authHeader)
    }

    val autoRunDatabaseCheck
        get() = preferenceAccessor.autoRunDatabaseCheckFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.autoRunDatabaseCheck
        )

    fun setAutoRunDatabaseCheck(value: Boolean) {
        preferenceAccessor.autoRunDatabaseCheck = value
    }
}
