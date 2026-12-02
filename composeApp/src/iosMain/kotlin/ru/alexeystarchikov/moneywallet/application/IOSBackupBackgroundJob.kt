package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.IOSBackupWorker
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageFactory
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.reports.domain.ReportEnumerator
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper

class IOSBackupBackgroundJob(
    private val authenticator: AuthLayerWrapper,
    private val wdb: IWorkDatabase,
    private val database: IMoneyWalletDatabase,
    private val preferencesToBackup: List<PreferenceBackupRestore>,
    private val reportEnumerator: ReportEnumerator,
    private val storageProvider: CustomReportStorageProvider,
    private val cloudStorageFactory: CloudStorageFactory,
    private val syncPreferences: SynchronizationPreferenceAccessor,
    private val timeService: TimeService,
    private val fileManager: FileManager,
    private val crashLogger: CrashLogger,
    private val databasePreferences: DatabasePreferenceAccessor
) : BackupBackgroundJob {
    override fun cancelAllSingle() {
//        TODO("IOSBackupBackgroundJob.cancelAllSingle: Not yet implemented")
    }

    override fun cancelPeriodically() {
        cancelDatabaseBackupFunction()
    }

    override fun launchOnce(authHeader: String) {
        CoroutineScope(Dispatchers.IO + Job()).launch {
            IOSBackupWorker(
                authHeader = authHeader,
                sourceFilename = null,
                authenticator = authenticator,
                wdb = wdb,
                database = database,
                preferencesToBackup = preferencesToBackup,
                reportEnumerator = reportEnumerator,
                storageProvider = storageProvider,
                cloudStorageFactory = cloudStorageFactory,
                syncPreferences = syncPreferences,
                timeService = timeService,
                fileManager = fileManager,
                crashLogger = crashLogger,
                databasePreferences = databasePreferences
            ).processWork(wdb, Work())
        }
    }

    override fun launchOnce(filename: String, authHeader: String) {
        CoroutineScope(Dispatchers.IO + Job()).launch {
            IOSBackupWorker(
                authHeader = authHeader,
                sourceFilename = filename,
                authenticator = authenticator,
                wdb = wdb,
                database = database,
                preferencesToBackup = preferencesToBackup,
                reportEnumerator = reportEnumerator,
                storageProvider = storageProvider,
                cloudStorageFactory = cloudStorageFactory,
                syncPreferences = syncPreferences,
                timeService = timeService,
                fileManager = fileManager,
                crashLogger = crashLogger,
                databasePreferences = databasePreferences
            ).processWork(wdb, Work())
        }
    }

    override fun launchPeriodically(daysPeriod: Int) {
        scheduleDatabaseBackupFunction(0)
    }
}

lateinit var scheduleDatabaseBackupFunction: (Int) -> Unit
lateinit var cancelDatabaseBackupFunction: () -> Unit
