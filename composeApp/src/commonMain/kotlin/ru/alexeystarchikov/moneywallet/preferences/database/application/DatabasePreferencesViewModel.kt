package ru.alexeystarchikov.moneywallet.preferences.database.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room3.RoomRawQuery
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.char
import kotlinx.io.RawSource
import kotlinx.io.Source
import kotlinx.io.buffered
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import kotlinx.io.writeString
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.getCurrentStore
import ru.alexeystarchikov.moneywallet.preferences.database.domain.RestoreDiagnostics
import ru.alexeystarchikov.moneywallet.preferences.database.domain.RestoreFailureClassifier
import ru.alexeystarchikov.moneywallet.preferences.database.domain.RestoreSupportEmail
import kotlin.time.Clock
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.application.getCrypto
import ru.alexeystarchikov.moneywallet.cloud.domain.service.CloudStorageAuthProvider
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletInternalDatabaseBuilderFactory
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper
import ru.alexeystarchikov.moneywallet.helpers.DatabaseHelper.SQLITE_HEADER
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.disableSync
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.database.domain.DaysEnum
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState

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
    private val dbBuilderFactory: MoneyWalletInternalDatabaseBuilderFactory,
    private val appServices: AppServices,
    private val backgroundWorkerHelper: BackgroundWorkerHelper,
    private val customReportStorageProvider: CustomReportStorageProvider,
    private val preferencesToRestore: List<PreferenceBackupRestore>,
    private val dashboardStorage: DashboardTotalsStorage,
    private val widgetHelper: WidgetHelper,
    private val crashLogger: CrashLogger,
    private val dataStoreFactory: DataStoreFactory,
    private val syncStatusProvider: SynchronizationStatusProvider
) : ViewModel() {
    data class RestoreError(
        val error: DatabaseHelper.Error,
        val message: String = "",
        val cause: Throwable? = null,
        /** Null when the size could not be read. */
        val backupSizeBytes: Long? = null,
    ) {
        companion object {
            val NoError: RestoreError = RestoreError(DatabaseHelper.Error.NoError, "")
        }
    }

    val dbRestoreError = MutableStateFlow(RestoreError.NoError)

    val hasAccountsFlow = database.accountRepo.all.map { it.isNotEmpty() }

    val autoBackup = dbPreferenceAccessor.autoBackupFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setAutoBackup(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoBackup(value)
        if (value)
            backupJob.launchPeriodically(dbPreferenceAccessor.autoBackupPeriodFlow.first().days)
        else
            backupJob.cancelPeriodically()
    }

    val authProvider = dbPreferenceAccessor.autoBackupAuthProviderFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, CloudStorageAuthProvider.Microsoft)
    val signedIn = authenticator.state
        .onEach {
            Log.d("", "Cloud backup sign-in state=$it")
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun setAuthProvider(value: CloudStorageAuthProvider) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoBackupAuthProvider(value)
    }

    val autoBackupPeriod = dbPreferenceAccessor.autoBackupPeriodFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, DaysEnum.`3days`)

    fun setAutoBackupPeriod(value: DaysEnum) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setAutoBackupPeriod(value)
        backupJob.launchPeriodically(value.days)
    }

    // Backups made before the date was stored are only known from the Android work log
    val lastBackupDateFlow =
        combine(
            dbPreferenceAccessor.lastBackupDateFlow,
            workDb.workDao.lastSuccessfulTaskWork("ru.alexeystarchikov.moneywallet.services.BackupWorker")
        ) { stored, work -> stored ?: work?.startDate }
            .map { date ->
                date?.let {
                    LocalDateTime.Format {
                        day()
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
                        .format(it)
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

    private var restoreJob: Job? = null

    /**
     * Copies the picked backup, decrypting it if necessary, and restores the database from it.
     * Does nothing while another backup is being restored, as both would use the same temp file.
     * [readSize] gives the size of the picked file for the support email; it may throw or return
     * a null or negative value when the size is unknown.
     */
    fun restoreBackup(readSize: () -> Long?, openBackup: () -> RawSource): Job =
        restoreJob?.takeIf { it.isActive }
            ?: viewModelScope.launch(Dispatchers.IO) {
                try {
                    copyAndRestore(readSize, openBackup)
                } finally {
                    // Also when the screen was left meanwhile
                    logFailure("restoreBackup cleanup") { deleteTemporaryFiles(TEMP_DATABASE) }
                }
            }.also { restoreJob = it }

    private suspend fun copyAndRestore(readSize: () -> Long?, openBackup: () -> RawSource) {
        val backupSize = runCatching(readSize).getOrNull()?.takeIf { it >= 0 }
        val error = try {
            openBackup().buffered().use { prepareBackup(it) }
        } catch (err: Exception) {
            reportRestorePreparationFailure(err, backupSize)
            return
        }
        // Copying does not notice that the screen was left
        currentCoroutineContext().ensureActive()
        if (error.hasNoError())
            restore(TEMP_DATABASE) {}
        else
            dbRestoreError.value = RestoreError(error, backupSizeBytes = backupSize)
    }

    private fun prepareBackup(backup: Source): DatabaseHelper.Error {
        if (backup.exhausted())
            return DatabaseHelper.Error.EmptyFile
        // Too short for a database, and for an encrypted one as well: a cipher block is 16 bytes
        if (!backup.request(SQLITE_HEADER.length.toLong()))
            return DatabaseHelper.Error.NotSqlite

        val header = backup.peek().use { it.readByteArray(SQLITE_HEADER.length) }.decodeToString()
        SystemFileSystem.sink(fileManager.getDatabasePath(TEMP_DATABASE)).buffered().use { sink ->
            if (header == SQLITE_HEADER)
                backup.transferTo(sink)
            else
                getCrypto().decrypt(backup, sink)
        }
        return DatabaseHelper.Error.NoError
    }

    /** Reports a failure that happened while preparing (copying/decrypting) the backup file. */
    private fun reportRestorePreparationFailure(err: Throwable, backupSizeBytes: Long?) {
        crashLogger.logError(err, "restoreDatabase preparation error")
        dbRestoreError.update {
            RestoreError(
                RestoreFailureClassifier.classify(err, DatabaseHelper.Error.DecryptionFailed),
                err.message ?: "",
                err,
                backupSizeBytes
            )
        }
    }

    fun restoreDatabase(path: String, onResult: (Boolean) -> Unit = {}): Job =
        viewModelScope.launch(Dispatchers.IO) { restore(path, onResult) }

    private suspend fun restore(path: String, onResult: (Boolean) -> Unit) {
        var backupSize: Long? = null
        try {
            checkAndRestore(path, onResult) { backupSize = it }
        } catch (err: CancellationException) {
            throw err
        } catch (err: Throwable) {
            crashLogger.logError(err, "restoreDatabase error", mutableMapOf("path" to path))
            dbRestoreError.update {
                RestoreError(
                    RestoreFailureClassifier.classify(err),
                    err.message ?: "",
                    err,
                    backupSize
                )
            }
            logFailure("restoreDatabase cleanup") { deleteTemporaryFiles(path) }
            onResult(false)
        }
    }

    private suspend fun checkAndRestore(
        path: String,
        onResult: (Boolean) -> Unit,
        onBackupSize: (Long?) -> Unit
    ) {
        val databaseFullPath = fileManager.getDatabasePath(path)
        val backupSize = runCatching { fileManager.getFileSize(databaseFullPath.toString()) }
            .getOrNull()
        onBackupSize(backupSize)
        val check = DatabaseHelper.checkDatabase(
            databaseFullPath,
            { dbBuilderFactory.create(path) },
            crashLogger
        )
        val checkException = check.exception
        val error = checkException
            ?.let { RestoreFailureClassifier.classify(it, check.error) }
            ?: check.error
        if (error == DatabaseHelper.Error.NoError) {
            doDatabaseRestore(path)
        } else {
            logFailure("restoreDatabase cleanup") { deleteTemporaryFiles(path) }
        }
        dbRestoreError.update {
            RestoreError(error, checkException?.message ?: "", checkException, backupSize)
        }
        onResult(error == DatabaseHelper.Error.NoError)
    }

    /** Opens an editable support email draft describing the last restore error. */
    fun contactSupport() = viewModelScope.launch(Dispatchers.IO) {
        val restoreError = dbRestoreError.value
        val email = RestoreSupportEmail.compose(
            RestoreDiagnostics(
                error = restoreError.error,
                cause = restoreError.cause,
                appVersion = BuildKonfig.VERSION_NAME,
                appVersionCode = BuildKonfig.VERSION_CODE.toString(),
                os = "${platform.name} ${platform.platform}",
                device = platform.deviceName,
                store = getCurrentStore(),
                appDbSchemaVersion = DB_VERSION,
                backupSizeBytes = restoreError.backupSizeBytes,
                backupSource = "local file",
                timestamp = Clock.System.now().toString(),
            )
        )
        val attachment = email.attachmentText
        if (attachment == null) {
            appServices.launchEmail(email.receiver, email.subject, email.body)
        } else {
            val attachmentPath =
                fileManager.getCachePath(RestoreSupportEmail.ATTACHMENT_FILE_NAME, true)
            SystemFileSystem.sink(attachmentPath).buffered().use { it.writeString(attachment) }
            appServices.launchEmailWithAttachment(
                email.receiver, email.subject, email.body, attachmentPath.toString()
            )
        }
    }

    /** The database is closed once a restore reaches its files: only a restart opens it again. */
    private var isRestartRequired = false

    /** Clears the error; restarts the app if the failed restore has already closed the database. */
    fun onRestoreErrorDismissed() {
        dbRestoreError.value = RestoreError.NoError
        if (isRestartRequired)
            appServices.restartApp()
    }

    /**
     * Replaces the current database with the backup at [path] and restarts the app.
     * If it throws, the previous database is back in place. Not cancellable, as leaving the screen
     * halfway would leave the app with a closed database.
     */
    private suspend fun doDatabaseRestore(path: String) {
        val screenJob = currentCoroutineContext().job
        withContext(NonCancellable) { replaceDatabase(path, screenJob) }
    }

    private suspend fun replaceDatabase(path: String, screenJob: Job) {
        val syncEnabled = syncPreferenceAccessor.syncEnabledFlow.first()
        val autoSyncEnabled = syncPreferenceAccessor.autoSyncEnabledFlow.first()
        val preferencesRollback =
            PreferencesRollback.prepare(customReportStorageProvider, preferencesToRestore)
        val swap = DatabaseFileSwap(fileManager.getDatabasePath("moneywallet.sqlite"))
        try {
            syncPreferenceAccessor.setAutoSyncEnabled(false)
            syncPreferenceAccessor.setSyncEnabled(false)
            // After disabling it, so that no other sync starts meanwhile
            syncStatusProvider.stopRunning()
            isRestartRequired = true
            // Open screens would query the closed database when the preferences are restored
            dataStoreFactory.stopUpdates()
            database.close()
            swap.replaceWith(fileManager.getDatabasePath(path))
            restorePreferences(preferencesRollback.reportStorageProvider)
            appPreferenceAccessor.readyToRestore()
            swap.commit()
        } catch (err: Throwable) {
            logFailure("restoreDatabase files rollback") { swap.rollback() }
            preferencesRollback.rollback {
                crashLogger.logError(it, "restoreDatabase preferences rollback")
            }
            logFailure("restoreDatabase sync settings rollback") {
                syncPreferenceAccessor.setSyncEnabled(syncEnabled)
                syncPreferenceAccessor.setAutoSyncEnabled(autoSyncEnabled)
            }
            // Nobody is left to dismiss the error dialog
            if (isRestartRequired && !screenJob.isActive)
                appServices.restartApp()
            throw err
        }

        // The restore is done: failures below must not be reported as a failed restore
        logFailure("restoreDatabase widgets update") { widgetHelper.updateAllWidgets(true) }
        logFailure("restoreDatabase cleanup") {
            swap.deletePrevious()
            deleteTemporaryFiles(path)
        }
        logFailure("restoreDatabase restart") { appServices.restartApp() }
    }

    private suspend fun restorePreferences(reportStorageProvider: CustomReportStorageProvider) {
        val db = MoneyWalletDatabase(
            MoneyWalletDatabaseInternal.createInstance(dbBuilderFactory.create("moneywallet.sqlite"))
        )
        try {
            PreferencesHelper.restoreValues(
                reportStorageProvider,
                db.optionDao.all.first(),
                db.idReferenceDao,
                preferencesToRestore,
                dashboardStorage,
                crashLogger
            )
        } finally {
            db.close()
        }
    }

    /** Removes the temp file and all its leftovers. */
    private fun deleteTemporaryFiles(path: String) {
        val file = fileManager.getDatabasePath(path)
        fileManager.listFiles(file.parent?.toString() ?: "")
            .filter { x -> x.startsWith(path) }
            .forEach { x -> SystemFileSystem.delete(fileManager.getDatabasePath(x)) }
    }

    private suspend fun logFailure(source: String, block: suspend () -> Unit) {
        try {
            block()
        } catch (err: Throwable) {
            crashLogger.logError(err, source)
        }
    }

    fun databaseFileSize(): Long =
        fileManager.getFileSize(fileManager.getDatabasePath("moneywallet.sqlite").toString())

    //    suspend fun shrinkDatabase() = database.serviceDao.vacuum()
    suspend fun shrinkDatabase() = database.statement("VACUUM") { step() }

    fun setResetSettings(value: String?) = viewModelScope.launch(Dispatchers.IO) {
        dbPreferenceAccessor.setResetDatabaseSettings(value)
    }

    val resetSettings = dbPreferenceAccessor.resetDatabaseSettingsFlow

    fun resetDatabase(helper: DatabaseResetHelper) =
        viewModelScope.launch(Dispatchers.IO) {
            syncPreferenceAccessor.setSyncEnabled(false)
            syncPreferenceAccessor.setAutoSyncEnabled(false)

            val databaseFullPath = fileManager.getDatabasePath("moneywallet.sqlite")
            if (helper.allData) {
                database.close()
                SystemFileSystem.delete(databaseFullPath)
            } else {
                if (syncPreferenceAccessor.syncEnabledFlow.first()) {
                    try {
                        BundledSQLiteDriver().open(databaseFullPath.toString())
                            .use { sqliteConnection -> sqliteConnection.disableSync() }
                    } catch (e: Exception) {
                        crashLogger.logError(
                            e,
                            "DatabaseResetPreferenceDialogFragmentCompat.deprovision"
                        )
                    }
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
                                database.serviceDao.exec(RoomRawQuery("Update Split SET $sb"))
                            }
                            if (helper.receiversData) {
                                if (sb.isNotEmpty()) {
                                    sb.append(", ")
                                }
                                sb.append("ReceiverReceiverID=NULL")
                            }
                            database.serviceDao.exec(
                                RoomRawQuery("Update `Transaction` SET $sb")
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
                                database.serviceDao.exec(RoomRawQuery("Update ScheduledSplit SET $sb"))
                            }
                            if (helper.receiversData) {
                                if (sb.isNotEmpty()) {
                                    sb.append(", ")
                                }
                                sb.append("ReceiverReceiverID=NULL")
                            }
                            database.serviceDao.exec(
                                RoomRawQuery("Update ScheduledTransaction SET $sb")
                            )
                        }
                    }
                    if (helper.receiversData) {
                        database.serviceDao.exec(RoomRawQuery("UPDATE Receiver SET ParentReceiverReceiverID=NULL"))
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
                }
                // Not possible within a transaction. The data is gone already: a failure must not prevent the restart
                logFailure("resetDatabase vacuum") { shrinkDatabase() }
            }
            dashboardStorage.reset()
            appPreferenceAccessor.readyToRestore()
            appServices.restartApp()
        }

    private suspend fun clearTable(tableName: String) {
        database.serviceDao.exec(RoomRawQuery("DELETE FROM `$tableName`"))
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

    fun runMaintenance() =
        backgroundWorkerHelper.runDatabaseMaintenance()

    fun runMaintenancePeriodically() =
        backgroundWorkerHelper.runDatabaseMaintenancePeriodically()
    fun cancelMaintenancePeriodically() =
        backgroundWorkerHelper.cancelDatabaseMaintenancePeriodically()

    private companion object {
        const val TEMP_DATABASE = "temp.sqlite"
    }
}
