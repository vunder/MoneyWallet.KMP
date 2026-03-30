package ru.alexeystarchikov.moneywallet.application

import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.JVMBackupWorker
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper

class JVMBackupBackgroundJob(
    private val authenticator: AuthLayerWrapper,
    private val wdb: IWorkDatabase,
    private val database: IMoneyWalletDatabase,
    private val preferencesToBackup: List<PreferenceBackupRestore>,
    private val reportEnumerator: ReportEnumerator,
    private val storageProvider: CustomReportStorageProvider,
    private val cloudStorageFactory: CloudStorageFactory,
    private val preferences: DatabasePreferenceAccessor,
    private val syncPreferences: SynchronizationPreferenceAccessor,
    private val timeService: TimeService,
    private val fileManager: FileManager,
    private val crashLogger: CrashLogger
) : BackupBackgroundJob {
    override fun cancelAllSingle() {
    }

    override fun cancelPeriodically() {
    }

    override fun launchOnce(authHeader: String) {
        JVMBackupWorker(
            authHeader = authHeader,
            sourceFilename = null,
            authenticator = authenticator,
            wdb = wdb,
            database = database,
            preferencesToBackup = preferencesToBackup,
            reportEnumerator = reportEnumerator,
            storageProvider = storageProvider,
            cloudStorageFactory = cloudStorageFactory,
            preferences = preferences,
            syncPreferences = syncPreferences,
            timeService = timeService,
            fileManager = fileManager,
            crashLogger = crashLogger
        ).start()
    }

    override fun launchOnce(filename: String, authHeader: String) {
        JVMBackupWorker(
            authHeader = authHeader,
            sourceFilename = filename,
            authenticator = authenticator,
            wdb = wdb,
            database = database,
            preferencesToBackup = preferencesToBackup,
            reportEnumerator = reportEnumerator,
            storageProvider = storageProvider,
            cloudStorageFactory = cloudStorageFactory,
            preferences = preferences,
            syncPreferences = syncPreferences,
            timeService = timeService,
            fileManager = fileManager,
            crashLogger = crashLogger
        ).start()
    }

    override fun launchPeriodically(daysPeriod: Int) {
        GlobalBus.post(ShowSnackbarMessageEvent("Periodical backup is not available yet on desktop"))
    }
}