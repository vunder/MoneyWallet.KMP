package ru.alexeystarchikov.moneywallet.synchronization

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.mimetis.dotmim.sync.Progress
import com.mimetis.dotmim.sync.SyncAgent
import com.mimetis.dotmim.sync.SyncOptions
import com.mimetis.dotmim.sync.SyncResult
import com.mimetis.dotmim.sync.args.ProgressArgs
import com.mimetis.dotmim.sync.args.onApplyChangesFailed
import com.mimetis.dotmim.sync.args.onTableChangesApplied
import com.mimetis.dotmim.sync.enumerations.ConflictResolution
import com.mimetis.dotmim.sync.enumerations.ConflictType
import com.mimetis.dotmim.sync.enumerations.SyncProvision
import com.mimetis.dotmim.sync.enumerations.SyncStage
import com.mimetis.dotmim.sync.serialization.Converter
import com.mimetis.dotmim.sync.set.SyncRow
import com.mimetis.dotmim.sync.sqlite.SqliteSyncProvider
import com.mimetis.dotmim.sync.utcNow
import com.mimetis.dotmim.sync.web.client.WebClientOrchestrator
import io.ktor.client.HttpClient
import io.ktor.network.sockets.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.until
import kotlinx.serialization.json.Json
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.dao.migrations.tableColumns
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.domain.NotificationSyncConflictResolution
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.fillSyncSetup
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Status
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import ru.alexeystarchikov.moneywallet.services.notifications.models.SqlTableNotification
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncService
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

class IOSSynchronizationWorker(
    private val options: SynchronizationOptions,
    private val syncService: SyncService,
    private val authWrapper: AuthLayerWrapper,
//    private val purchaseService: ServerLicenseService,
    private val httpClient: HttpClient,
    private val wdb: IWorkDatabase,
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    private val appPreferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val widgetHelper: WidgetHelper,
    private val fileManager: FileManager,
    private val appServices: AppServices,
    private val platform: Platform,
    private val crashLogger: CrashLogger,
    private val appAnalytics: AppAnalytics
) {
    private var showSyncResults = false
    private var showWithResultsOnly = false

    fun run() {
        runBlocking {
            Log.d("", "run ${this@IOSSynchronizationWorker::class.qualifiedName}")
            val startDate = currentLocalDateTime()

            val lastWork = wdb.workDao.lastTaskWorkSingle(
                this@IOSSynchronizationWorker::class.qualifiedName ?: ""
            )

            Log.d("", "run. Checking condition with lastWork=${lastWork}")
            if (!canDoWork(lastWork))
                return@runBlocking

            val work = Work(
                id = Uuid.new(),
                name = this@IOSSynchronizationWorker::class.qualifiedName,
                startDate = startDate,
                type = getLaunchType()
            )
            wdb.workDao.add(work)
//            for (kv in inputData.keyValueMap) {
            wdb.worklogDao.add(
                Worklog(
                    id = Uuid.new(),
                    parentId = work.id,
                    name = "syncType",
                    value = options.syncType.toString(),
                    type = "inputData"
                )
            )
            wdb.worklogDao.add(
                Worklog(
                    id = Uuid.new(),
                    parentId = work.id,
                    name = "jobType",
                    value = options.jobType,
                    type = "inputData"
                )
            )
//            }
//            if (tags.isNotEmpty())
//                wdb.worklogDao.add(
//                    Worklog(
//                        id = Uuid.new(),
//                        parentId = work.id,
//                        name = "tags",
//                        value = tags.joinToString(","),
//                        type = "tags"
//                    )
//                )

            try {
                processWork(wdb, work)
            } catch (e: Throwable) {
                if (e !is kotlin.coroutines.cancellation.CancellationException)
                    crashLogger.logError(e, "BackgroundWorker")
                work.apply {
                    finishDate = currentLocalDateTime()
                    status = Status.Failure
                }
                wdb.workDao.update(work)
                wdb.worklogDao.add(
                    Worklog(
                        id = Uuid.new(),
                        parentId = work.id,
                        name = "doWork.exception.message",
                        value = e.message
                    )
                )
                wdb.worklogDao.add(
                    Worklog(
                        id = Uuid.new(),
                        parentId = work.id,
                        name = "doWork.exception.stackTrace",
                        value = e.stackTraceToString()
                    )
                )

//                onException(e)
            }
        }
    }

    private suspend fun canDoWork(lastWork: Work?): Boolean {
        // Do not process in case sync disabled
        if (!syncPreferenceAccessor.syncEnabledFlow.first()) {
            Log.d("sync", "Can not run sync, it is disabled")
            return false
        }

        // Do not process in case auto-sync disabled and this is periodic task
        if (options.jobType == "periodic"
            && !syncPreferenceAccessor.autoSyncEnabledFlow.first()
        ) {
            Log.d("sync", "Can not run periodic sync, autosync it is disabled")
            return false
        }

        // Do not process if there is a running task
//        getWorkInfos(applicationContext).filter { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED }
//        if (getWorkInfos(applicationContext).count { it.state == WorkInfo.State.RUNNING } > 1) {
//            Log.d("sync", "Can not run sync, while other is in progress")
//            return false
//        }

        // For manual sync and sync after changes in app - always allow to run
        if (options.jobType == "auto" || options.jobType == "manual")
            return true

        if (lastWork != null) {
            val period = syncPreferenceAccessor.autoSyncPeriodFlow.first()
            val minutesPeriod = period.toHours() * 60
            val minutesSinceLastRun =
                lastWork.finishDate?.toInstant(TimeZone.currentSystemDefault())
                    ?.until(Clock.System.now(), DateTimeUnit.MINUTE)

            // Do process if difference between last run and current time is less than 75% of sync period
            if (lastWork.status == Status.Success
                && minutesSinceLastRun != null
                && minutesSinceLastRun < minutesPeriod * 0.75
            ) {
                Log.d(
                    "sync",
                    "Can not run periodic sync, sync period was not reached. LastTime=${lastWork.finishDate} minutesPeriod=$minutesPeriod minutesSinceLastRun=$minutesSinceLastRun"
                )
                return false
            }
        }

        return true
    }

    private fun getLaunchType(): LaunchType =
        when (options.jobType) {
            "periodic" -> LaunchType.Periodical
            "auto" -> LaunchType.Auto
            "manual" -> LaunchType.Manual
            else -> LaunchType.Unknown
        }

    suspend fun processWork(wdb: IWorkDatabase, work: Work) {
        val topSpan = appAnalytics.startSpan("sync.processWork")
        topSpan.setAttribute("job-type", options.jobType)
        topSpan.setAttribute("tags", options.tags)
        val timestamp = utcNow()

//        setProgress(resultData)
//        notificationManager = NotificationManagerCompat.from(applicationContext)
        //Creating notification
        createNotificationChannel()

        showSyncResults = syncPreferenceAccessor.syncShowResultsFlow.first()
        showWithResultsOnly =
            syncPreferenceAccessor.showSyncNotificationsWithResultsOnlyFlow.first()

        val dontShowNotifications = options.forceHideNotifications || !showSyncResults
//        if (!dontShowNotifications && ActivityCompat.checkSelfPermission(
//                applicationContext,
//                Manifest.permission.POST_NOTIFICATIONS
//            ) == PackageManager.PERMISSION_GRANTED
//        ) {
//            createNotificationBuilder(CHANNEL_ID, GROUP_ID)
//                .setContentTitle(getString(R.string.notifications_sync_title))
//                .setProgress(0, 0, true)
//                .build()
//                .let { notificationManager.notify(notificationId, it) }
//        }

        var userId = options.userId
        var authHeader = options.authHeader

        if (userId.isBlank() || authHeader.isBlank()) {
//            updateNotification(R.string.prefs_sync_signing_in)
            try {
                if (!authWrapper.initialize()) {
                    val authSpan = topSpan.startNew("auth")
                    val msalChannel = Channel<AuthState>()
                    val s = CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                        authWrapper.currentState.let { state ->
                            if (state.isDeterministic()) {
                                msalChannel.send(state)
                                this.cancel()
                            }
                        }
                        authWrapper.state
                            .onEach { Log.d("", "authWrapper.state $it") }
                            .filter {
                                it.isDeterministic()
                            }
                            .collect { state ->
                                msalChannel.send(state)
                                this.cancel()
                            }
                    }
                    val s1 = CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                        delay(10.seconds)
                        s.cancelAndJoin()
                    }
                    val state = msalChannel.receiveCatching()
                    s1.cancelAndJoin()
                    s.cancelAndJoin()
                    if (!state.isSuccess || state.getOrNull() == AuthState.WaitingToStart || authWrapper.authHeader.isBlank()) {
                        authSpan.checkpoint("authErrorNotification")
                        authErrorNotification()
                        finishWithError(wdb, work, "auth", "bad auth status")
                        authSpan.end(false)
                        topSpan.end(false)
                        return
                    }
                    authSpan.end(true)
                }
                userId = authWrapper.userId
                authHeader = authWrapper.authHeader
            } catch (exception: Throwable) {
                topSpan.checkpoint("exception-auth")
                Log.e("sync", "Auth init error", exception)
                if (exception !is CancellationException) {
                    crashLogger.logError(exception, "SynchronizationWorker.signin")

//                    if (applicationContext.isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)) {
//                        val builder = createNotificationBuilder(CHANNEL_ID, GROUP_ID)
//                            .setContentTitle(getString(R.string.notifications_sync_failed))
//                            .setStyle(
//                                Notification.BigTextStyle()
////                            .setBigContentTitle(getString(R.string.notifications_sync_failed))
//                                    .bigText(getString(R.string.notifications_sync_failed_auth_error) + "\n\n${exception.getCauseException().message ?: exception.message}")
//                            )
                    errorNotification("Sign-in API call error", exception)
//                        notificationManager.notify(Random.nextInt(), builder.build())
//                    }
                }
//                notificationManager.cancel(notificationId)

                finishWithError(wdb, work, "signin", exception)

                topSpan.end(false)
                return
            }
        }

////        updateNotification(R.string.prefs_sync_license_getting_data)
//        try {
//            val licenseSpan = topSpan.startNew("license")
//            val licenseData = purchaseService.licenseStatus(authHeader)
//            if (!licenseData.succeed || licenseData.data?.isValid == false) {
//                licenseSpan.checkpoint("invalid")
//                if (licenseData.data == null) {
//                    licenseCheckErrorNotification(
//                        userId,
//                        licenseData.error ?: ""
//                    )
//                    finishWithError(wdb, work, "license", "license get error")
//                    licenseSpan.setAttribute("error-type", "license get error")
//                } else if (licenseData.succeed && (licenseData.statusCode != "404" && licenseData.statusCode != "NotFound") && licenseData.data.validity < Validity.Valid) {
//                    licenseErrorNotification(
//                        userId,
//                        licenseData.error ?: "",
//                        licenseData.data.validity
//                    )
//                    finishWithError(wdb, work, "license", "license invalid")
//                    licenseSpan.setAttribute("error-type", "invalid license")
//                } else {
//                    noLicenseErrorNotification(
//                        userId,
//                        licenseData.error ?: "",
//                        licenseData.statusCode != "404" && licenseData.statusCode != "NotFound"
//                    )
//                    licenseSpan.setAttribute("error-type", "license not found")
//                    finishWithError(wdb, work, "license", "license not found")
//                }
//                licenseSpan.setAttribute("error", licenseData.error ?: "")
//                licenseSpan.end(false)
//                topSpan.end(false)
//                return
//            }
//            licenseSpan.end(true)
//        } catch (exception: Throwable) {
//            topSpan.checkpoint("exception-license")
//            Log.e("sync", "License get error", exception)
//            when (exception) {
//                is SocketTimeoutException -> networkErrorNotification(
//                    exception
//                )
//
////                is CancellationException -> notificationManager.cancel(notificationId)
//                else -> {
//                    if (exception::class.simpleName == "HttpException"
//                        && exception.message?.contains("unauth", true) == true
//                    )
//                        authErrorNotification()
//                    else {
//                        crashLogger.logError(exception, "SynchronizationWorker.license")
////                        if (applicationContext.isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)) {
////                            val builder = createNotificationBuilder(CHANNEL_ID, GROUP_ID)
////                                .setContentTitle(getString(R.string.notifications_sync_failed))
////                                .setStyle(
////                                    Notification.BigTextStyle()
////                                        .bigText(getString(R.string.notifications_sync_failed_api_call_error) + "\n\n${exception.getCauseException().message ?: exception.message}")
////                                )
////                            notificationManager.notify(notificationId, builder.build())
//                        errorNotification("License API call error", exception)
////                        } else {
////                            notificationManager.cancel(notificationId)
////                        }
//                    }
//                }
//            }
//
//            finishWithError(wdb, work, "license", exception)
//
//            topSpan.end(false)
//            return
//        }

        val databaseFullPath = fileManager.getDatabasePath("moneywallet.sqlite").toString()
        BundledSQLiteDriver().open(databaseFullPath).use { sqliteConnection ->
            topSpan.checkpoint("fillSyncSetup")
            val syncSetup = sqliteConnection.fillSyncSetup()

//            updateNotification(R.string.notifications_sync_getting_user_data)
            var scopeId: Uuid? = null
            var deleteMetaData = false
            try {
                topSpan.checkpoint("getting-scope")
                val hasScopeTable =
                    sqliteConnection.prepare("SELECT name FROM sqlite_master WHERE type='table' AND name='scope_info';")
                        .use { cursor ->
                            cursor.step()
                        }
                if (hasScopeTable) {
                    scopeId =
                        sqliteConnection.prepare("SELECT sync_scope_id FROM scope_info")
                            .use { cursor ->
                                if (cursor.step())
                                    Uuid.fromByteArray(cursor.getBlob(0))
                                else
                                    null
                            }
                }
            } catch (exception: Throwable) {
                topSpan.checkpoint("exception-getSyncScope")
                crashLogger.logError(exception, "SynchronizationWorker.getSyncScope")

//                if (applicationContext.isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)) {
//                    val builder = createNotificationBuilder(CHANNEL_ID, GROUP_ID)
//                        .setContentTitle(getString(R.string.notifications_sync_failed))
//                        .setStyle(
//                            Notification.BigTextStyle()
////                            .setBigContentTitle(getString(R.string.notifications_sync_failed))
//                                .bigText(getString(R.string.notifications_sync_failed_scope_info) + "\n\n${exception.getCauseException().message ?: exception.message}")
//                        )
//                    notificationManager.notify(notificationId, builder.build())
                errorNotification("Error while getting local sync status", exception)
//                } else {
//                    notificationManager.cancel(notificationId)
//                }

                finishWithError(wdb, work, "getSyncScope", exception)

//                return Result.failure(resultData)
                topSpan.end(false)
                return
            }
            val getUserDataSpan = topSpan.startNew("getUserData")
            val userData = try {
                val r = syncService.getUserData(authHeader, scopeId)
                getUserDataSpan.end(true)
                r
            } catch (exception: Throwable) {
                topSpan.checkpoint("exception-getUserData")
                Log.e("sync", "Get user data error", exception)
                when (exception) {
                    is SocketTimeoutException -> networkErrorNotification(exception)
//                    is CancellationException -> notificationManager.cancel(notificationId)
                    else -> {
                        if (exception is UnauthorizedException)
                            authErrorNotification()
                        else {
                            crashLogger.logError(
                                exception,
                                "SynchronizationWorker.SyncService.getUserData"
                            )
//                            if (applicationContext.isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)) {
//                                val builder = createNotificationBuilder(CHANNEL_ID, GROUP_ID)
//                                    .setContentTitle(getString(R.string.notifications_sync_title))
//                                    .setStyle(
//                                        Notification.BigTextStyle()
//                                            .setBigContentTitle(getString(R.string.notifications_sync_failed))
//                                            .bigText(getString(R.string.notifications_sync_failed_get_user_data) + "\n\n${exception.getCauseException().message ?: exception.message}")
//                                    )
//                                notificationManager.notify(notificationId, builder.build())
                            errorNotification("Error while getting user data", exception)
//                            } else {
//                                notificationManager.cancel(notificationId)
//                            }
                        }
                    }
                }

                finishWithError(wdb, work, "getUserData", exception)

                getUserDataSpan.end(false)
                topSpan.end(false)
//                return Result.failure(resultData)
                return
            }

            var clearCurrentData =
                options.syncType == SynchronizationOptions.SYNC_REPLACE_DATA_FROM_SERVER
            //No sync on client -> checking for unique primary keys
            if (scopeId == null && !clearCurrentData) {// && !userData.hasAnyData)
                val queryDataSpan = topSpan.startNew("query-data")
                try {
                    var updated = 0
                    val keysSpans = queryDataSpan.startNew("keys-update")
                    for (table in syncSetup.tables) {
                        // Executing query to update all duplicated primary key values
                        // SELECT {TABLE_COLUMN} FROM `{TABLE_NAME}` GROUP BY {TABLE_COLUMN} HAVING COUNT(*)>1
                        val column = sqliteConnection.tableColumns(table.tableName)
                            .firstOrNull { it.isPK && it.type == "TEXT" } ?: continue
                        sqliteConnection.execSQL("UPDATE [${table.tableName}] SET ${column.name}=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE ${column.name} IN (SELECT ${column.name} FROM [${table.tableName}] GROUP BY ${column.name} HAVING COUNT(*)>1)")
                        updated += sqliteConnection.prepare("SELECT changes()")
                            .use { cursor ->
                                if (cursor.step())
                                    cursor.getInt(0)
                                else
                                    0
                            }
                    }
                    keysSpans.end(true)
                    if (updated == 0 && userData.hasAnyData) {
                        val querySpan = queryDataSpan.startNew("query-data-count")
                        querySpan.checkpoint("transaction")
                        val transactionsCount =
                            sqliteConnection.prepare("SELECT COUNT(*) FROM `Transaction`")
                                .use { cursor ->
                                    if (cursor.step())
                                        cursor.getInt(0)
                                    else
                                        0
                                }
                        querySpan.checkpoint("budget")
                        val budgetsCount =
                            sqliteConnection.prepare("SELECT COUNT(*) FROM `Budget`")
                                .use { cursor ->
                                    if (cursor.step())
                                        cursor.getInt(0)
                                    else
                                        0
                                }
                        querySpan.checkpoint("scheduled-transaction")
                        val scheduledTransactionsCount =
                            sqliteConnection.prepare("SELECT COUNT(*) FROM `ScheduledTransaction`")
                                .use { cursor ->
                                    if (cursor.step())
                                        cursor.getInt(0)
                                    else
                                        0
                                }
                        querySpan.checkpoint("project")
                        val projectsCount =
                            sqliteConnection.prepare("SELECT COUNT(*) FROM `Project`")
                                .use { cursor ->
                                    if (cursor.step())
                                        cursor.getInt(0)
                                    else
                                        0
                                }
                        querySpan.end(true)
                        if (transactionsCount == 0 && budgetsCount == 0 && scheduledTransactionsCount == 0 && projectsCount == 0) {
                            //"Empty" database. Clearing all tables and processing sync
                            clearCurrentData = true
                        }
                    }
                    queryDataSpan.end(true)
                } catch (exception: Throwable) {
                    topSpan.checkpoint("exception-getKeys")
                    Log.e("sync", "Unique keys error", exception)
//                    if (applicationContext.isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)) {
//                        val builder = createNotificationBuilder(CHANNEL_ID, GROUP_ID)
//                            .setContentTitle(getString(R.string.notifications_sync_title))
//                            .setSubText(getString(R.string.notifications_sync_failed))
//                            .setContentText("${exception.getCauseException().message ?: exception.message}")
//                        notificationManager.notify(notificationId, builder.build())
                    errorNotification("Synchronization failed", exception)
//                    } else {
//                        notificationManager.cancel(notificationId)
//                    }
//
                    finishWithError(wdb, work, "getData", exception)

//                    return Result.failure(resultData)
                    queryDataSpan.end(false)
                    topSpan.end(false)
                    return
                }
            }
            if (scopeId == null
                && userData.hasAnyData
                && !clearCurrentData
                && options.syncType == SynchronizationOptions.SYNC_UNKNOWN
            ) {
                topSpan.checkpoint("request-manual-resolution")
                //Takes a lot of time
                //Options:
                // -get server changes
                // -replace server with local data
                // -process sync (may take several minutes)
                Log.w("sync", "Need manual decision on sync")

                GlobalBus.post(
                    NotificationSyncConflictResolution.Request(
                        userId = userId,
                        authHeader = authHeader,
                        jobType = options.jobType,
                        hideEmptyNotifications = options.hideEmptyNotifications,
                        forceHideNotifications = options.forceHideNotifications,
                        wifiOnly = options.wifiOnly
                    )
                )

                finishWithSuccess(wdb, work, "sync-has-data", "need response from user")
                sqliteConnection.close()
//                return Result.success()
                topSpan.end(true)
                return
            } else if (scopeId != null && !userData.hasAnyData && !userData.hasScope) {
                //No data on server!!!
                //Forcing sync to server
                //Need to remove tracking and then sync. Otherwise "looks like there are no changes and nothing to send to server"
                deleteMetaData = true
            }

//            updateNotification(
//                R.string.notifications_sync_progress,
//                R.string.notifications_sync_progress_preparing_changes
//            )

            if (clearCurrentData) {
                val cleanupSpan = topSpan.startNew("cleanup-data")
                for (table in syncSetup.tables) {
                    sqliteConnection.execSQL("DELETE FROM [${table.tableName}]")
                }
                cleanupSpan.end(true)
                // Forcing to delete metadata to get all data from the server
                deleteMetaData = true
            }
            var currencyUpdated = false
            var accountsUpdated = false
            var transactionsUpdated = false
            var schedulesUpdated = false
            var budgetsUpdated = false

            val serverOrchestrator = WebClientOrchestrator(
                "https://sync-api.money-wallet.net/",
                httpClient,
                authHeader,
                object : Converter {
                    override val key: String
                        get() = "UserId"

                    override fun beforeSerialize(row: SyncRow) {
                        row["UserId"] = userId
                    }

                    override fun afterDeserialized(row: SyncRow) {
                        row["UserId"] = null
                    }
                }
            )
            val clientProvider = SqliteSyncProvider(sqliteConnection)
            val syncOptions = SyncOptions(useVerboseErrors = true)
            val agent =
                SyncAgent(clientProvider, serverOrchestrator, syncOptions, syncSetup).apply {
                    localOrchestrator.onTableChangesApplied { args ->
                        Log.d(
                            "sync",
                            "onTableChangesApplied tableName=${args.tableChangesApplied.tableName}"
                        )
                        if (args.tableChangesApplied.tableName == "CurrencyRate"
                            || args.tableChangesApplied.tableName == "Currency"
                        ) currencyUpdated = true

                        accountsUpdated = accountsUpdated
                                || (args.tableChangesApplied.tableName == "Account")
                        budgetsUpdated = budgetsUpdated
                                || args.tableChangesApplied.tableName == "Budget"
                                || args.tableChangesApplied.tableName == "BudgetAccount"
                                || args.tableChangesApplied.tableName == "BudgetProject"
                                || args.tableChangesApplied.tableName == "BudgetCategory"
                                || args.tableChangesApplied.tableName == "BudgetReceiver"
                                || args.tableChangesApplied.tableName == "BudgetTag"
                        transactionsUpdated = transactionsUpdated
                                || args.tableChangesApplied.tableName == "Transaction"
                                || args.tableChangesApplied.tableName == "Split"
                        schedulesUpdated = schedulesUpdated
                                || args.tableChangesApplied.tableName == "ScheduledTransaction"
                                || args.tableChangesApplied.tableName == "ScheduledSplit"
                    }
                    localOrchestrator.onApplyChangesFailed { args ->
                        // For Account table always resetting Balance field
                        // When account balance updated on server and client any resolution policy
                        // will lead to wrong Balance value
                        if (args.conflict.remoteRow.table.tableName == "Account"
                            && args.conflict.type != ConflictType.RemoteExistsLocalNotExists
                            && args.conflict.type != ConflictType.RemoteIsDeletedLocalNotExists
                            && args.conflict.hasLocalRow()
                            && args.conflict.localRow["Balance"] != null
                            && args.conflict.remoteRow["Balance"] != args.conflict.localRow["Balance"]
                        ) {
                            accountsUpdated = true
                            args.resolution = ConflictResolution.MergeRow
                            args.finalRow["Balance"] = null
                        }
                        // For Budget table always resetting Balance field
                        // When budget balance updated on server and client any resolution policy
                        // will lead to wrong Balance value
                        if (args.conflict.remoteRow.table.tableName == "Budget"
                            && args.conflict.type != ConflictType.RemoteExistsLocalNotExists
                            && args.conflict.type != ConflictType.RemoteIsDeletedLocalNotExists
                            && args.conflict.hasLocalRow()
                            && args.conflict.localRow["Balance"] != null
                            && args.conflict.remoteRow["Balance"] != args.conflict.localRow["Balance"]
                        ) {
                            accountsUpdated = true
                            args.resolution = ConflictResolution.MergeRow
                            args.finalRow["Balance"] = null
                        }
                    }
                }

            val notificationsScope = CoroutineScope(Dispatchers.Default)
            var hasError = false
            val progress = object : Progress<ProgressArgs> {
                override fun report(value: ProgressArgs) {
                    Log.d(
                        "sync-progress",
                        "LOCAL[${value.eventId}]. ${value.context.syncStage}: ${value.message} ${
                            platform.formatNumber(value.progressPercentage)
                        }% (${value.hint})(${value.context.sessionId})"
                    )

                    if (hasError || value.context.syncStage != SyncStage.ChangesApplying)
                        return

                    if (!dontShowNotifications) {
                        progressNotification(
                            notificationsScope,
                            (value.progressPercentage * 100).toInt(),
                            value.context.syncStage.toMessage()
                        )
                    }
                }
            }

//                    localOrchestrator.onMigrating { args -> args.cancel = true }

            if (deleteMetaData) {
                val deleteMetadataSpan = topSpan.startNew("delete-metadata")
                agent.localOrchestrator.deleteMetadatas(progress = progress)
                agent.localOrchestrator.deprovision(
                    mutableSetOf(
                        SyncProvision.TrackingTable,
                        SyncProvision.StoredProcedures,
                        SyncProvision.Triggers,
                        SyncProvision.ClientScope
                    )
                )
                deleteMetadataSpan.end(true)
            } else {
                // Creating tracking tables if necessary
                val trackingTableSpan = topSpan.startNew("create-tracking-tables")
                agent.localOrchestrator.provision(
                    agent.localOrchestrator.getSchema(),
                    mutableSetOf(SyncProvision.TrackingTable, SyncProvision.Triggers),
                    progress = progress
                )
                trackingTableSpan.end(true)
            }

            var s1: SyncResult
            val syncSpan = topSpan.startNew("sync")
            try {
                syncSpan.checkpoint("get-client-scope")
                val scope = agent.localOrchestrator.getClientScope(progress = progress)
                syncSpan.checkpoint("start-sync")
                s1 = agent.synchronize(progress = progress)
                if (scope.isNewScope && !clearCurrentData) {
                    wdb.worklogDao.add(
                        Worklog(
                            id = Uuid.new(),
                            parentId = work.id,
                            name = "initial_sync_result",
                            value = Json.encodeToString(s1)
                        )
                    )
                    syncSpan.checkpoint("get-schema")
                    // Get local schema
                    val schema = agent.localOrchestrator.getSchema(progress = progress)
                    // Update all rows on the client side that does not have any tracking rows
                    syncSpan.checkpoint("update-untracked-rows")
                    agent.localOrchestrator.updateUntrackedRows(schema, progress = progress)
                    syncSpan.checkpoint("re-sync")
                    s1 = agent.synchronize(progress = progress)
                }
                syncSpan.end(true)
            } catch (exception: Throwable) {
                topSpan.checkpoint("exception-sync")
                Log.e("sync", "Sync in-progress error", exception)
                hasError = true

                when (exception) {
                    is SocketTimeoutException -> networkErrorNotification(exception)
//                    is CancellationException -> notificationManager.cancel(notificationId)
                    else -> {
                        if (exception::class.simpleName == "HttpException"
                            && exception.message?.contains("unauth", true) == true
                        ) {
                            authErrorNotification()
                        } else {
                            val syncProps = mutableMapOf(
                                "local.ctx.syncStage" to (agent.localOrchestrator.syncContext?.syncStage?.name
                                    ?: ""),
                                "remote.ctx.syncStage" to (agent.remoteOrchestrator.syncContext?.syncStage?.name
                                    ?: "")
                            )
                            crashLogger.logError(
                                exception,
                                "SynchronizationWorker.sync",
                                syncProps
                            )
//                            if (applicationContext.isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)) {
//                                val builder = createNotificationBuilder(CHANNEL_ID, GROUP_ID)
//                                    .setContentTitle(getString(R.string.notifications_sync_title))
//                                    .setStyle(
//                                        Notification.BigTextStyle()
//                                            .setBigContentTitle(getString(R.string.notifications_sync_failed))
//                                            .bigText(getString(R.string.notifications_sync_failed_sync) + "\n\n${exception.getCauseException().message ?: exception.message}")
//                                    )
//                                notificationManager.notify(notificationId, builder.build())
                            errorNotification("Error while database synchronization", exception)
//                            } else {
//                                notificationManager.cancel(notificationId)
//                            }
                        }
                    }
                }

                finishWithError(wdb, work, "sync", exception)

                syncSpan.end(false)
                topSpan.end(false)
//                return Result.failure(resultData)
                return
            }

            finishWithSuccess(wdb, work, "SyncResult", Json.encodeToString(s1))

            finishNotification(s1, SyncResult.getVConfDuration(timestamp, utcNow()))

            // Resetting dashboard data
            if (s1.totalChangesApplied > 0 || clearCurrentData || currencyUpdated) {
                topSpan.checkpoint("dashboard-reset-and-widget-update")
                dashboardStorage.reset()
                widgetHelper.updateAllWidgets()
            }

            if (accountsUpdated) {
                Log.d("sync", "Sending accounts change notification")
                GlobalBus.post(SqlTableNotification("Account"))
            }
            if (transactionsUpdated)
                GlobalBus.post(SqlTableNotification("Transaction"))
            if (schedulesUpdated)
                GlobalBus.post(SqlTableNotification("ScheduledTransaction"))
            if (budgetsUpdated)
                GlobalBus.post(SqlTableNotification("Budget"))
            if (clearCurrentData) {
                topSpan.checkpoint("app-restart-notify")
                appPreferenceAccessor.readyToRestore()
                appServices.restartApp()
            }
        }

        topSpan.end(true)
//        return Result.success(resultData)
        return
    }

//    override fun onException(e: Throwable) {
//        notificationManager.cancel(notificationId)
//    }

    private fun createNotificationChannel() {
//        val name = getString(R.string.notifications_sync_channel_name)
//        val descriptionText = getString(R.string.notifications_sync_channel_description)
//        val importance = NotificationManager.IMPORTANCE_MIN
//        val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
//            setShowBadge(false)
//            description = descriptionText
//        }
//        // Register the channel with the system
//        val notificationManager =
//            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
//        notificationManager.createNotificationChannel(channel)
//
//        // Important messages channel
//        notificationManager.createNotificationChannel(
//            NotificationChannel(
//                IMPORTANT_CHANNEL_ID,
//                getString(R.string.notifications_sync_important_channel_name),
//                NotificationManager.IMPORTANCE_DEFAULT
//            ).apply {
//                description =
//                    getString(R.string.notifications_sync_important_channel_description)
//            }
//        )
    }

    private suspend fun updateNotification(messageId: Int, subId: Int = 0) {
//        val message = getString(messageId)
//        setProgress(resultDataBuilder.apply {
//            putString(PROGRESS_MESSAGE, message)
//            if (subId > 0)
//                putString("$PROGRESS_MESSAGE.sub", getString(subId))
//        }.build())
    }

    private fun progressNotification(
        scope: CoroutineScope,
        progress: Int,
        subMessage: String = ""
    ) {
//        scope.launch {
//            setProgress(
//                resultDataBuilder
//                    .putString(PROGRESS_MESSAGE, subMessage)
//                    .putInt(PROGRESS_VALUE, progress)
//                    .build()
//            )
//        }
//        GlobalBus.post(ShowSnackbarMessageEvent(subMessage))
    }

    private fun finishNotification(syncResult: SyncResult, duration: String) {
        val dontShow = options.forceHideNotifications || !showSyncResults
        val hideEmpty = options.hideEmptyNotifications || showWithResultsOnly
        if (dontShow || (hideEmpty && !syncResult.hasChanges)) {
            // Dismiss notification when forcing to hide finish notification or do not show empty (zero) results
//            notificationManager.cancel(notificationId)
//        } else if (ActivityCompat.checkSelfPermission(
//                applicationContext,
//                Manifest.permission.POST_NOTIFICATIONS
//            ) == PackageManager.PERMISSION_GRANTED
//        ) {
//            val builder = createNotificationBuilder(CHANNEL_ID, GROUP_ID)
//                .setContentTitle(getString(R.string.notifications_sync_title))
//                .setStyle(
//                    Notification.BigTextStyle()
//                        .setBigContentTitle(getString(R.string.notifications_sync_done))
//                        .bigText(
//                            getString(
//                                R.string.notifications_sync_changes,
//                                syncResult.totalChangesApplied,
//                                syncResult.totalChangesDownloaded,
//                                syncResult.totalChangesUploaded,
//                                syncResult.totalResolvedConflicts
//                            )
//                        )
//                )
//                .setSubText(
//                    getString(
//                        R.string.notifications_sync_duration,
//                        duration
//                    )
//                )
//                .setAutoCancel(true)
//            notificationManager.notify(notificationId, builder.build())
        } else {
//            notificationManager.cancel(notificationId)
            GlobalBus.post(
                ShowSnackbarMessageEvent(
                    message = syncResult.toString(),
                    canDismiss = true
                )
            )
//        GlobalBus.post(
//            InformationNotification(
//                title = "Synchronizing database",
//                message = "Synchronization successfully complete\n$syncResult"
//            )
//        )
        }
    }

    private fun authErrorNotification() {
        Log.e("sync", "Authentication required")
//        if (ActivityCompat.checkSelfPermission(
//                applicationContext,
//                Manifest.permission.POST_NOTIFICATIONS
//            ) != PackageManager.PERMISSION_GRANTED
//        ) {
//            notificationManager.cancel(notificationId)
//            return
//        }
//
//        // Create an Intent for the activity you want to start
//        val resultIntent = Intent(applicationContext, SignInHandlerActivity::class.java).apply {
//            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
//            putExtra(SignInHandlerActivity.SIGN_IN_ID, true)
//            putExtra(SignInHandlerActivity.NOTIFICATION_ID, notificationId)
//            putExtra(SignInHandlerActivity.ACTION_AFTER, SignInHandlerActivity.SYNC_NORMAL)
//            putExtra(JOB_TYPE, inputData.getString(JOB_TYPE))
//            putExtra(
//                HIDE_EMPTY_NOTIFICATION,
//                inputData.getBoolean(HIDE_EMPTY_NOTIFICATION, false) || showWithResultsOnly
//            )
//            putExtra(
//                FORCE_HIDE_NOTIFICATION,
//                inputData.getBoolean(FORCE_HIDE_NOTIFICATION, false) || !showSyncResults
//            )
//        }
//        val resultPendingIntent = PendingIntent.getActivity(
//            applicationContext,
//            0,
//            resultIntent,
//            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
//        )
//
//        val builder = createNotificationBuilder(IMPORTANT_CHANNEL_ID, GROUP_ID)
//            .setContentTitle(getString(R.string.notifications_sync_title))
//            .setStyle(
//                Notification.BigTextStyle()
//                    .setBigContentTitle(getString(R.string.notifications_sync_failed))
//                    .bigText(getString(R.string.notifications_sync_failed_auth))
//            )
//            .setSubText(getString(R.string.notifications_sync_failed_auth_click))
//            .setContentIntent(resultPendingIntent)
//        notificationManager.notify(notificationId, builder.build())
        GlobalBus.post(ShowSnackbarMessageEvent("Authentication required"))
    }

//    private fun licenseErrorNotification(userId: String, error: String, validity: Validity) {
//        Log.e("sync", "No active license")
////        if (ActivityCompat.checkSelfPermission(
////                applicationContext,
////                Manifest.permission.POST_NOTIFICATIONS
////            ) != PackageManager.PERMISSION_GRANTED
////        ) {
////            notificationManager.cancel(notificationId)
////            return
////        }
////
////        // Create an Intent for the activity you want to start
////        val resultIntent = Intent(applicationContext, ActionReceiver::class.java).apply {
////            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
////            putExtra(ActionReceiver.SUPPORT_REQUEST_ID, "LicenseInvalid")
////            putExtra("UserId", userId)
////            putExtra("Error", "$error. License validity is $validity")
////            putExtra(SignInHandlerActivity.NOTIFICATION_ID, notificationId)
////        }
////        val resultPendingIntent =
////            PendingIntent.getBroadcast(
////                applicationContext,
////                1,
////                resultIntent,
////                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
////            )
////        val builder = createNotificationBuilder(IMPORTANT_CHANNEL_ID, GROUP_ID)
////            .setContentTitle(getString(R.string.notifications_sync_failed))
////            .setContentText(getString(R.string.notifications_sync_failed_license_check))
////            .setSubText(getString(R.string.notifications_sync_failed_license_check_license_invalid))
////            .addAction(
////                createNotificationAction(
////                    R.drawable.ic_support_black_24,
////                    R.string.prefs_sync_support_request,
////                    resultPendingIntent
////                )
////            )
////        notificationManager.notify(notificationId, builder.build())
//        GlobalBus.post(ShowSnackbarMessageEvent("No active license"))
//    }
//
//    private fun noLicenseErrorNotification(userId: String, error: String, hasLicense: Boolean) {
////        if (ActivityCompat.checkSelfPermission(
////                applicationContext,
////                Manifest.permission.POST_NOTIFICATIONS
////            ) != PackageManager.PERMISSION_GRANTED
////        ) {
////            notificationManager.cancel(notificationId)
////            return
////        }
////
////        // Create an Intent for the activity you want to start
////        val resultIntent = Intent(applicationContext, ActionReceiver::class.java).apply {
////            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
////            putExtra(ActionReceiver.SUPPORT_REQUEST_ID, "BackgroundSync")
////            putExtra("UserId", userId)
////            putExtra("Error", error)
////            putExtra(SignInHandlerActivity.NOTIFICATION_ID, notificationId)
////        }
////        // Get the PendingIntent containing the entire back stack
////        val supportPendingIntent = PendingIntent.getBroadcast(
////            applicationContext,
////            1,
////            resultIntent,
////            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
////        )
////
////        val purchaseIntent =
////            Intent(
////                Intent.ACTION_VIEW,
////                "mwapp://prefs/sync_preferences?action=ResetLicense&notificationId=$notificationId".toUri()
////            ).apply {
////                flags = Intent.FLAG_ACTIVITY_NEW_TASK
////            }
////        // Create the TaskStackBuilder and add the intent, which inflates the back stack
////        val purchaseStackBuilder = TaskStackBuilder.create(applicationContext)
////        purchaseStackBuilder.addNextIntentWithParentStack(purchaseIntent)
////        // Get the PendingIntent containing the entire back stack
////        val purchasePendingIntent =
////            purchaseStackBuilder.getPendingIntent(
////                2,
////                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
////            )!!
////
////        val builder = createNotificationBuilder(IMPORTANT_CHANNEL_ID, GROUP_ID)
////            .setContentTitle(getString(R.string.notifications_sync_failed))
////            .setContentText(
////                getString(
////                    if (hasLicense)
////                        R.string.notifications_sync_failed_license_check
////                    else
////                        R.string.notifications_sync_failed_license_check_no_license
////                )
////            )
////            .setSubText(getString(R.string.notifications_sync_failed_license_check_license_invalid))
////            /// TODO: NotificationCompat.Action.Builder(R.drawable.ic_prev, "Previous", prevPendingIntent).build();
////            /// Notification.Action action = new Notification.Action.Builder(
////            ///     Icon.createWithResource(this, R.drawable.ic_prev),
////            ///     "action string",
////            ///     pendingIntent).build();
////            .addAction(
////                createNotificationAction(
////                    R.drawable.ic_shopping_cart_black_24dp,
////                    R.string.prefs_sync_buy_description,
////                    purchasePendingIntent
////                )
////            )
////            .addAction(
////                createNotificationAction(
////                    R.drawable.ic_support_black_24,
////                    R.string.prefs_sync_support_request,
////                    supportPendingIntent
////                )
////            )
////        notificationManager.notify(notificationId, builder.build())
//        GlobalBus.post(ShowSnackbarMessageEvent("No license: $error"))
//    }
//
//    private fun licenseCheckErrorNotification(userId: String, error: String) {
////        if (ActivityCompat.checkSelfPermission(
////                applicationContext,
////                Manifest.permission.POST_NOTIFICATIONS
////            ) != PackageManager.PERMISSION_GRANTED
////        ) {
////            notificationManager.cancel(notificationId)
////            return
////        }
////
////        // Create an Intent for the activity you want to start
////        val resultIntent = Intent(applicationContext, ActionReceiver::class.java).apply {
////            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
////            putExtra(ActionReceiver.SUPPORT_REQUEST_ID, "BackgroundSync")
////            putExtra("UserId", userId)
////            putExtra("Error", error)
////            putExtra(SignInHandlerActivity.NOTIFICATION_ID, notificationId)
////        }
////        // Get the PendingIntent containing the entire back stack
////        val supportPendingIntent = PendingIntent.getBroadcast(
////            applicationContext,
////            1,
////            resultIntent,
////            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
////        )
////
////        val builder = createNotificationBuilder(IMPORTANT_CHANNEL_ID, GROUP_ID)
////            .setContentTitle(getString(R.string.notifications_sync_failed))
////            .setContentText(getString(R.string.notifications_sync_failed_license_check_error))
////            .setSubText(error)
////            .addAction(
////                createNotificationAction(
////                    R.drawable.ic_support_black_24,
////                    R.string.prefs_sync_support_request,
////                    supportPendingIntent
////                )
////            )
////        notificationManager.notify(notificationId, builder.build())
//        if (!error.contains("Socket timeout has expired", true))
//            GlobalBus.post(ShowSnackbarMessageEvent("License check error: $error"))
//    }

    private fun errorNotification(title: String, exception: Throwable) {
//                                    .setContentTitle(getString(R.string.notifications_sync_title))
//                                    .setStyle(
//                                        Notification.BigTextStyle()
//                                            .setBigContentTitle(getString(R.string.notifications_sync_failed))
//                                            .bigText(getString(R.string.notifications_sync_failed_sync) + "\n\n${exception.getCauseException().message ?: exception.message}")
//                                    )

        GlobalBus.post(
            ShowSnackbarMessageEvent(
                message = "${title}\n\n" + (exception.getCauseException().message
                    ?: exception.message),
                canDismiss = true
            )
        )
    }

    private fun networkErrorNotification(exception: Throwable) {
        Log.e("sync", "Network error", exception)
//        if (ActivityCompat.checkSelfPermission(
//                applicationContext,
//                Manifest.permission.POST_NOTIFICATIONS
//            ) != PackageManager.PERMISSION_GRANTED
//        ) {
//            notificationManager.cancel(notificationId)
//            return
//        }
//
//        val builder = createNotificationBuilder(CHANNEL_ID, GROUP_ID)
//            .setContentTitle(getString(R.string.notifications_sync_failed))
//            .setStyle(
//                Notification.BigTextStyle()
//                    .bigText(getString(R.string.notifications_sync_failed_network_issue) + "\n\n${exception.getCauseException().message ?: exception.message}")
//                    .setSummaryText(exception.localizedMessage)
//            )
//        notificationManager.notify(notificationId, builder.build())
        GlobalBus.post(ShowSnackbarMessageEvent(message = "Network error", canDismiss = true))
    }

    private suspend fun finishWithError(
        wdb: IWorkDatabase,
        work: Work,
        source: String,
        exception: Throwable
    ) {
        if (exception is kotlin.coroutines.cancellation.CancellationException)
            cancelWork(wdb, work)
        else {
            work.apply {
                finishDate = currentLocalDateTime()
                status = Status.Failure
            }
            wdb.workDao.update(work)
            wdb.worklogDao.add(
                Worklog(
                    id = Uuid.new(),
                    parentId = work.id,
                    name = "${source}.exception.message",
                    value = exception.message
                )
            )
            wdb.worklogDao.add(
                Worklog(
                    id = Uuid.new(),
                    parentId = work.id,
                    name = "${source}.exception.type",
                    value = exception::class.qualifiedName
                )
            )
        }
    }

    private suspend fun cancelWork(
        wdb: IWorkDatabase,
        work: Work,
    ) {
        wdb.worklogDao.removeChildren(work.id)
        wdb.workDao.remove(work)
    }

    private suspend fun finishWithError(
        wdb: IWorkDatabase,
        work: Work,
        source: String,
        explanation: String
    ) {
        work.apply {
            finishDate = currentLocalDateTime()
            status = Status.Failure
        }
        wdb.workDao.update(work)
        wdb.worklogDao.add(
            Worklog(
                id = Uuid.new(),
                parentId = work.id,
                name = "$source.reason",
                value = explanation
            )
        )
    }

    private suspend fun finishWithSuccess(
        wdb: IWorkDatabase,
        work: Work,
        source: String,
        explanation: String
    ) {
        work.apply {
            finishDate = currentLocalDateTime()
            status = Status.Success
        }
        wdb.workDao.update(work)
        wdb.worklogDao.add(
            Worklog(
                id = Uuid.new(),
                parentId = work.id,
                name = "$source.finish",
                value = explanation
            )
        )
    }

    private fun SyncStage.toMessage(): String =
        when (this) {
            SyncStage.SchemaReading -> "Reading local database"
            SyncStage.Provisioning -> "Creating service tables"
            SyncStage.Deprovisioning -> "Deleting service tables"
            SyncStage.ChangesSelecting -> "Getting local changes"
            SyncStage.ChangesApplying -> "Applying new changes"
            SyncStage.Migrating -> "Migrating database version"
            SyncStage.MetadataCleaning -> "Removing service data"
            else -> ""
        }

    private fun Throwable.getCauseException(maxLevel: Int = 20): Throwable {
        var exception = this
        var level = 0
        while (level++ < maxLevel && exception.cause != null)
            exception = exception.cause!!
        return exception
    }

    companion object {
        private const val PERIODIC_JOB_UNIQUE_NAME = "periodic_databaseFullSync"
        private const val JOB_UNIQUE_NAME = "databaseFullSync"
        private const val ANY_JOB_UNIQUE_NAME = "databaseFullSync_any"
        const val PROGRESS_MESSAGE = "progress_message"
        const val PROGRESS_VALUE = "progress_value"
        const val JOB_TYPE = "job_type"
        const val CHANNEL_ID = "database_sync_channel"
        const val IMPORTANT_CHANNEL_ID = "database_sync_channel_important"
        private const val GROUP_ID = "Sync"
        private const val USER_ID = "UserId"
        private const val AUTH_HEADER = "AuthHeader"
        const val HIDE_EMPTY_NOTIFICATION = "HideEmptyNotification"
        const val FORCE_HIDE_NOTIFICATION = "ForceHideNotification"

//        fun launchOnce(
//            context: Context,
//            userId: String = "",
//            authHeader: String = "",
//            hideEmptyNotification: Boolean = false,
//            forceHideNotification: Boolean = false,
//            scheduleSyncState: String = "",
//            autoLaunch: Boolean = false,
//            forceJobType: String = "",
//            wifiOnly: Boolean
//        ) {
//            val constraints = Constraints.Builder()
//                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
//                .build()
//            val syncRequest = OneTimeWorkRequest.Builder(JVMSynchronizationWorker::class.java)
//                .setConstraints(constraints)
//                .addTag(JOB_UNIQUE_NAME)
//                .addTag(ANY_JOB_UNIQUE_NAME)
//                .setInputData(
//                    Data.Builder()
//                        .putString(USER_ID, userId)
//                        .putString(AUTH_HEADER, authHeader)
//                        .putBoolean(HIDE_EMPTY_NOTIFICATION, hideEmptyNotification)
//                        .putBoolean(FORCE_HIDE_NOTIFICATION, forceHideNotification)
//                        .putString(JOB_TYPE, if (autoLaunch) "auto" else "manual")
//                        .apply {
//                            if (scheduleSyncState.isNotEmpty())
//                                putString(
//                                    SignInHandlerActivity.SCHEDULE_SYNC,
//                                    scheduleSyncState
//                                )
//                            val jobType = when {
//                                forceJobType.isNotBlank() -> forceJobType
//                                autoLaunch -> "auto"
//                                else -> "manual"
//                            }
//                            putString(JOB_TYPE, jobType)
//                        }
//                        .build()
//                )
//                .build()
//            WorkManager.getInstance(context)
//                .enqueueUniqueWork(
//                    JOB_UNIQUE_NAME,
//                    ExistingWorkPolicy.KEEP,
//                    syncRequest
//                )
//        }
//
//        fun getWorkInfos(context: Context): List<WorkInfo> =
//            WorkManager.getInstance(context).getWorkInfosByTag(ANY_JOB_UNIQUE_NAME).get()
//
//        fun getWorkInfosFlow(context: Context): Flow<List<WorkInfo>> =
//            WorkManager.getInstance(context).getWorkInfosByTagFlow(ANY_JOB_UNIQUE_NAME)
//
//        fun launchPeriodically(
//            context: Context,
//            hoursPeriod: Double,
//            wifiOnly: Boolean
//        ) {
//            val constraints = Constraints.Builder()
//                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
//                .build()
//            val syncRequest = PeriodicWorkRequest.Builder(
//                JVMSynchronizationWorker::class.java,
//                (hoursPeriod * 60).toLong(),
//                TimeUnit.MINUTES
//            )
//                .setConstraints(constraints)
//                .addTag(PERIODIC_JOB_UNIQUE_NAME)
//                .addTag(ANY_JOB_UNIQUE_NAME)
//                .setInputData(
//                    Data.Builder()
//                        .putBoolean(HIDE_EMPTY_NOTIFICATION, true)
//                        .putString(JOB_TYPE, "periodic")
//                        .build()
//                )
//                .build()
//            WorkManager.getInstance(context)
//                .enqueueUniquePeriodicWork(
//                    PERIODIC_JOB_UNIQUE_NAME,
//                    ExistingPeriodicWorkPolicy.KEEP,
//                    syncRequest
//                )
//        }
//
//        fun cancelPeriodically(context: Context) =
//            WorkManager.getInstance(context).cancelAllWorkByTag(PERIODIC_JOB_UNIQUE_NAME)
    }
}
