package ru.alexeystarchikov.moneywallet.preferences.database.application

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.RoomRawQuery
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.io.files.SystemFileSystem
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.vacuum
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.AppHelper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.disableSync
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DaysEnum
import ru.alexeystarchikov.moneywallet.preferences.database.domain.FileManager
import ru.alexeystarchikov.moneywallet.preferences.database.domain.SavedBackupModel
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.toImmutableList
import java.io.File

class DatabasePreferencesViewModel(
    private val dbPreferenceAccessor: DatabasePreferenceAccessor,
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val authenticator: AuthLayerWrapper,
    val database: IMoneyWalletDatabase,
    workDb: IWorkDatabase,
    private val platform: Platform,
    private val backupJob: BackupBackgroundJob,
    private val fileManager: FileManager,
    private val dbBuilderFactory: MoneyWalletInternalDatabaseBuilderFactory
) : ViewModel() {
    val dbRestoreError = MutableStateFlow(DatabaseHelper.Error.NoError)

    val hasAccountsFlow = database.accountRepo.all.map { it.isNotEmpty() }

    val autoBackup = dbPreferenceAccessor.autoBackupFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setAutoBackup(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoBackup(value)
    }

    val authProvider = dbPreferenceAccessor.autoBackupAuthProviderFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, AuthProvider.Microsoft)
    val signedIn = authenticator.state
        .onEach {
            Log.d("", "sign-in state=$it")
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun setAuthProvider(value: AuthProvider) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoBackupAuthProvider(value)
    }

    val autoBackupPeriod = dbPreferenceAccessor.autoBackupPeriodFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, DaysEnum.`3days`)

    fun setAutoBackupPeriod(value: DaysEnum) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoBackupPeriod(value)
    }

    val lastFinishedWorkFlow =
        workDb.workDao.lastTaskWork("BackupWorker")//BackupWorker::class.java.name)
            .map { lastFinishedWork ->
                lastFinishedWork?.let {
                    LocalDateTime.Format {
                        dayOfMonth()
                        char(' ')
                        monthName(MonthNames(platform.getShortMonthNames()))
                        char(' ')
                        year()
                        char(' ')
                        hour()
                        char(':')
                        minute()
                        char(':')
                        second()
                    }
                        .format(it.startDate)
                }
            }

    suspend fun initCloudStorage(forceSignIn: Boolean = true): Boolean {
        val channel = Channel<Boolean>()
        authenticator.initialize(forceSignIn)
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            authenticator.state
                .filter { it.isDeterministic() }
                .map { it == AuthState.SignedIn }
                .take(1)
                .catch { channel.send(false) }
                .collect { channel.send(it) }
        }

        return channel.receive()
    }

    suspend fun cloudSignOut() = authenticator.signOut().firstOrNull()

    fun launchDatabaseBackup() {
        backupJob.cancelAllSingle()
        backupJob.launchOnce(authenticator.authHeader)
    }

    val autoRunDatabaseCheck = dbPreferenceAccessor.autoRunDatabaseCheckFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setAutoRunDatabaseCheck(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoRunDatabaseCheck(value)
    }

    fun restoreDatabase(context: Context, path: String, onResult: (Boolean) -> Unit) =
        viewModelScope.launch(Dispatchers.IO + SupervisorJob()) {
            val databaseFullPath = fileManager.getDatabasePath("moneywallet.sqlite")
            val error = DatabaseHelper.checkDatabase(
                databaseFullPath,
                { -> dbBuilderFactory.create("moneywallet.sqlite") })
            if (error == DatabaseHelper.Error.NoError) {
                doDatabaseRestore(context, path)
            }
            dbRestoreError.update { error }
            onResult(error == DatabaseHelper.Error.NoError)
        }

    private suspend fun doDatabaseRestore(context: Context, path: String) {
        syncPreferenceAccessor.setAutoSyncEnabled(false)
        syncPreferenceAccessor.setSyncEnabled(false)
        database.close()
        SystemFileSystem.delete(fileManager.getDatabasePath("moneywallet.sqlite"))
        SystemFileSystem.atomicMove(
            fileManager.getDatabasePath(path),
            fileManager.getDatabasePath("moneywallet.sqlite")
        )
        appPreferenceAccessor.readyToRestore()
        AppHelper.triggerRebirth(context, MainActivity::class.java)
        SystemFileSystem.delete(fileManager.getDatabasePath(("temp.sqlite")))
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
                    ?.toImmutableList() ?: persistentListOf()
            }
        } else {
            _savedBackupsFlow.update { persistentListOf() }
        }
    }

    fun launchSavedBackupUpload(filename: String) =
        backupJob.launchOnce(filename, authenticator.authHeader)

    suspend fun shrinkDatabase() = database.serviceDao.vacuum()

    fun setResetSettings(value: String?) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setResetDatabaseSettings(value)
    }

    val resetSettings = dbPreferenceAccessor.resetDatabaseSettingsFlow

    fun resetDatabase(helper: DatabaseResetHelper, context: Context) =
        viewModelScope.launch(Dispatchers.IO) {
            syncPreferenceAccessor.setSyncEnabled(false)
            syncPreferenceAccessor.setSyncEnabled(false)

            val databaseFullPath = fileManager.getDatabasePath("moneywallet.sqlite")
            if (helper.allData) {
                database.close()
                SystemFileSystem.delete(databaseFullPath)
            } else {
                try {
                    BundledSQLiteDriver().open(databaseFullPath.toString())
                        .use { sqliteConnection ->
                            sqliteConnection.disableSync()
                        }
                } catch (e: Exception) {
                    CrashesHelper.logError(
                        e,
                        "DatabaseResetPreferenceDialogFragmentCompat.deprovision"
                    )
                }

                database.runInTransaction {
                    if (helper.budgetsData) {
                        clearTable("BudgetCategory")
                        clearTable("BudgetAccount")
                        clearTable("BudgetProject")
                        clearTable("BudgetReceiver")
                        clearTable("BudgetTag")
                        clearTable("Budget")
                        appPreferenceAccessor.setBudgetsOrder(emptyList())
                    }
                    if (helper.categoriesData || helper.projectsData || helper.receiversData) {
                        if (!helper.transactionsData) {
                            val sb = StringBuilder()
                            if (helper.categoriesData) {
                                sb.append("CategoryCategoryID=NULL")
                            }
                            if (helper.projectsData) {
                                if (sb.isNotEmpty()) {
                                    sb.append(", ")
                                }
                                sb.append("ProjectProjectID=NULL")
                            }
                            if (sb.isNotEmpty()) {
                                database.serviceDao.exec(
                                    RoomRawQuery(
                                        String.format(
                                            "Update Split SET %s",
                                            sb.toString()
                                        )
                                    )
                                )
                            }
                            if (helper.receiversData) {
                                if (sb.isNotEmpty()) {
                                    sb.append(", ")
                                }
                                sb.append("ReceiverReceiverID=NULL")
                            }
                            database.serviceDao.exec(
                                RoomRawQuery(
                                    String.format(
                                        "Update `Transaction` SET %s",
                                        sb.toString()
                                    )
                                )
                            )
                        }
                        if (helper.scheduleData) {
                            val sb = StringBuilder()
                            if (helper.categoriesData) {
                                sb.append("CategoryCategoryID=NULL")
                            }
                            if (helper.projectsData) {
                                if (sb.isNotEmpty()) {
                                    sb.append(", ")
                                }
                                sb.append("ProjectProjectID=NULL")
                            }
                            if (sb.isNotEmpty()) {
                                database.serviceDao.exec(
                                    RoomRawQuery(
                                        String.format(
                                            "Update ScheduledSplit SET %s",
                                            sb.toString()
                                        )
                                    )
                                )
                            }
                            if (helper.receiversData) {
                                if (sb.isNotEmpty()) {
                                    sb.append(", ")
                                }
                                sb.append("ReceiverReceiverID=NULL")
                            }
                            database.serviceDao.exec(
                                RoomRawQuery(
                                    String.format(
                                        "Update ScheduledTransaction SET %s",
                                        sb.toString()
                                    )
                                )
                            )
                        }
                    }
                    if (helper.receiversData) {
                        clearTable("Receiver")
                    }
                    if (helper.categoriesData) {
                        database.serviceDao.exec(RoomRawQuery("UPDATE Category SET ParentCategoryCategoryID=NULL"))
                        clearTable("Category")
                    }
                    if (helper.projectsData) {
                        database.serviceDao.exec(RoomRawQuery("UPDATE Project SET ParentProjectProjectID=NULL"))
                        clearTable("Project")
                    }
                    if (helper.transactionsData) {
                        clearTable("TransactionImage")
                        clearTable("TransactionLocation")
                        clearTable("Split")
                        database.serviceDao.exec(RoomRawQuery("UPDATE `Transaction` SET OtherTransactionTransactionID=NULL"))
                        clearTable("Transaction")
                    } else {
                        if (helper.imagesData) {
                            clearTable("TransactionImage")
                        }
                    }
                    if (helper.scheduleData) {
                        clearTable("HistoryScheduledSplit")
                        clearTable("HistoryScheduledTransaction")
                        clearTable("ScheduledSplit")
                        clearTable("ScheduledTransaction")
                    }
                    if (helper.groupsData) {
                        clearTable("AccountGroupPair")
                        clearTable("AccountsGroup")
                    }
                    if (helper.accountsData) {
                        clearTable("Account")
                        appPreferenceAccessor.setAccountsOrder(emptyList())
                    }
                    if (helper.currenciesData) {
                        clearTable("CurrencyRate")
                        clearTable("Currency")
                    }
                    if (helper.transactionsData && !helper.accountsData) {
                        database.serviceDao.exec(RoomRawQuery("UPDATE Account SET Balance=NULL;"))
                    }
                    if (helper.transactionsData || helper.budgetsData) {
                        database.serviceDao.exec(RoomRawQuery("UPDATE Budget SET Balance=NULL,BalanceLastUpdate=NULL;"))
                    }
                    database.serviceDao.vacuum()
                }
            }
            appPreferenceAccessor.readyToRestore()
            AppHelper.triggerRebirth(context, MainActivity::class.java)
        }

    private suspend fun clearTable(tableName: String) {
        database.serviceDao.exec(RoomRawQuery(String.format("DELETE FROM `%s`", tableName)))
        database.serviceDao.getSequence(tableName)?.let {
            database.serviceDao.exec(RoomRawQuery("UPDATE sqlite_sequence SET seq=0 WHERE name=?") {
                it.bindText(1, tableName)
            })
        } ?: run {
            database.serviceDao.exec(
                RoomRawQuery(
                    "INSERT INTO sqlite_sequence (name, seq) VALUES (?, 0)"
                ) {
                    it.bindText(1, tableName)
                }
            )
        }
    }
}
