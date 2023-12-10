package ru.alexeystarchikov.moneywallet.preferences.application

import android.app.Activity
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.AppHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.preferences.domain.SavedBackupModel
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import java.io.File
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
    val dbRestoreError = MutableStateFlow(DatabaseHelper.Error.NoError)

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

    fun restoreDatabase(context: Context, path: String): Boolean {
        val error = DatabaseHelper.checkDatabase(context, path)
        if (error == DatabaseHelper.Error.NoError)
            doDatabaseRestore(context, path)
        dbRestoreError.update { error }
        return error == DatabaseHelper.Error.NoError
    }

    private fun doDatabaseRestore(context: Context, path: String) {
        preferenceAccessor.autoSyncEnabled = false
        preferenceAccessor.syncEnabled = false
        database.close()
        SQLiteDatabase.deleteDatabase(context.getDatabasePath("moneywallet.sqlite"))
        context.getDatabasePath(path)
            .renameTo(context.getDatabasePath("moneywallet.sqlite"))
        PreferencesHelper.readyToRestore(context)
        PreferencesHelper.resetDashboard(context)
        AppHelper.triggerRebirth(context, MainActivity::class.java)
        SQLiteDatabase.deleteDatabase(context.getDatabasePath("temp.sqlite"))
    }

    private val _savedBackupsFlow = MutableStateFlow(persistentListOf<SavedBackupModel>())
    val savedBackups = _savedBackupsFlow.asStateFlow()

    fun refreshSavedBackups(context: Context) {
        val savedFilesDir = File(context.filesDir.path + "/Copies")
        if (savedFilesDir.exists()) {
            _savedBackupsFlow.update {
                savedFilesDir.list()?.map { name ->
                    val file = File(savedFilesDir, name)
                    SavedBackupModel(
                        name,
                        file.path,
                        file.length()
                    )
                }
                    ?.toPersistentList() ?: persistentListOf()
            }
        } else {
            _savedBackupsFlow.update { persistentListOf() }
        }
    }

    fun launchSavedBackupUpload(context: Context, filename: String) =
        BackupWorker.launchOnce(context, filename, authenticator.authHeader)

    fun shrinkDatabase() = database.openHelper.writableDatabase.execSQL("VACUUM;")

    companion object {
        const val DELETE_ALL_DATA = "DeleteAllData"
        const val DELETE_ACCOUNTS = "DeleteAccounts"
        const val DELETE_GROUP_OF_ACCOUNTS = "DeleteGroupOfAccounts"
        const val DELETE_TRANSACTIONS = "DeleteTransactions"
        const val DELETE_RECEIVERS = "DeleteReceivers"
        const val DELETE_CATEGORIES = "DeleteCategories"
        const val DELETE_PROJECTS = "DeleteProjects"
        const val DELETE_SCHEDULED_TRANSACTION = "DeleteScheduledTransactions"
        const val DELETE_BUDGETS = "DeleteBudgets"
        const val DELETE_CURRENCIES = "DeleteCurrencies"
        const val DELETE_IMAGES = "DeleteImages"
    }
}
