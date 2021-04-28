package ru.alexeystarchikov.moneywallet.synchronization

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.work.*
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dotmim.sync.Progress
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncAgent
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncResult
import ru.alexeystarchikov.moneywallet.dotmim.sync.args.ProgressArgs
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncProvision
import ru.alexeystarchikov.moneywallet.dotmim.sync.enumerations.SyncStage
import ru.alexeystarchikov.moneywallet.dotmim.sync.serialization.Converter
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncRow
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SetupColumns
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SetupTable
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.SyncSetup
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.SqliteSyncProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.WebClientOrchestrator
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.preferences.SettingsActivity
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Validity
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.hasAnyData
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthState
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.DotmimService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.net.SocketTimeoutException
import java.util.*
import javax.inject.Inject
import kotlin.random.Random

class SynchronizationWorker(context: Context, workerParams: WorkerParameters) : BasicCoroutineWorker(context, workerParams) {
    private lateinit var builder: Notification.Builder
    private lateinit var notificationManager: NotificationManagerCompat
    private val notificationId = Random.nextInt()

    @Inject
    lateinit var dotmimService: DotmimService

    @Inject
    lateinit var msalWrapper: MSALWrapper

    @Inject
    lateinit var purchaseService: PurchaseService

    @Inject
    lateinit var database: MoneyWalletDatabase

    override suspend fun doWork(): Result {
        (applicationContext as? App)?.appComponent?.inject(this)

        notifyStatus(progress = true, success = true)
        setProgress(resultData)
        //Creating notification
        createNotificationChannel()
        @Suppress("DEPRECATION")
        builder = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(applicationContext, CHANNEL_ID) else Notification.Builder(applicationContext))
                .setSmallIcon(R.drawable.ic_stat_tile)
                .setContentTitle(getString(R.string.notifications_sync_title))
                .setProgress(0, 0, true)
        notificationManager = NotificationManagerCompat.from(applicationContext)

        var userId = this.inputData.getString("UserId")
        var authHeader = this.inputData.getString("AuthHeader")

        if (userId.isNullOrBlank() || authHeader.isNullOrBlank()) {
            updateNotification(R.string.prefs_sync_signing_in)
            if (!msalWrapper.initialize(applicationContext)) {
                val msalChannel = Channel<AuthState>()
                GlobalScope.launch {
                    var unknownCounter = 0
                    msalWrapper.state
                            .filter { state ->
                                if (state == AuthState.Unknown && unknownCounter == 0) {
                                    // Skipping first Unknown as an  initial state
                                    // Next one could be an error
                                    ++unknownCounter
                                    false
                                } else
                                    state == AuthState.NeedToSignIn || state == AuthState.SignedIn
                            }
                            .collect { state ->
                                msalChannel.send(state)
                            }
                }
                if (msalChannel.receive() == AuthState.Unknown || msalWrapper.authHeader.isBlank()) {
                    authErrorNotification()
                    notifyStatus(progress = false, success = false)
                    return Result.failure(resultData)
                }
            }
            userId = msalWrapper.userId
            authHeader = msalWrapper.authHeader
        }

        updateNotification(R.string.prefs_sync_license_getting_data)
        try {
            val licenseData = purchaseService.licenseStatus(authHeader)
            if (!licenseData.succeed || !licenseData.data!!.isValid) {
                if (licenseData.succeed && (licenseData.statusCode != "404" && licenseData.statusCode != "NotFound") && licenseData.data!!.validity < Validity.Valid) {
                    licenseErrorNotification(userId, licenseData.error
                            ?: "", licenseData.data.validity)
                } else {
                    noLicenseErrorNotification(userId, licenseData.error
                            ?: "", licenseData.statusCode != "404" && licenseData.statusCode != "NotFound")
                }

                notifyStatus(progress = false, success = false)
                return Result.failure(resultData)
            }
        } catch (exception: Throwable) {
            CrashesHelper.logError(exception, "SynchronizationWorker.license")

            if (exception is SocketTimeoutException) {
                networkErrorNotification(exception)
            } else {
                builder
                        .setStyle(Notification.BigTextStyle()
                                .setBigContentTitle(getString(R.string.notifications_sync_failed))
                                .bigText(getString(R.string.notifications_sync_failed_api_call_error) + "\n\n${exception.cause?.message}")
                                .setSummaryText(exception.localizedMessage)
                        )
                        .setProgress(0, 0, false)
                        .setOngoing(false)
                        .setOnlyAlertOnce(false)
                        .setAutoCancel(false)
                notificationManager.notify(notificationId, builder.build())
            }

            notifyStatus(progress = false, success = false)
            return Result.failure(resultData)
        }

        val syncSetup = SyncSetup()
        fillSyncSetup(syncSetup)

        updateNotification(R.string.notifications_sync_getting_user_data)
        var scopeId: UUID? = null
        var deleteMetaData = false
        database.openHelper.use { dbHelper ->
            dbHelper.readableDatabase.use { database ->
                val hasScopeTable = database.query("SELECT name FROM sqlite_master WHERE type='table' AND name='scope_info';").use { cursor ->
                    cursor.moveToNext()
                }
                if (hasScopeTable) {
                    scopeId = database.query("SELECT sync_scope_id FROM scope_info").use { cursor ->
                        if (cursor.moveToNext())
                            UUID.fromString(cursor.getString(0))
                        else
                            null
                    }
                }
                val userData = try {
                    dotmimService.getUserData(authHeader, scopeId)
                } catch (exception: Throwable) {
                    CrashesHelper.logError(exception, "SynchronizationWorker.dotmimService.getUserData")

                    if (exception is SocketTimeoutException) {
                        networkErrorNotification(exception)
                    } else {
                        builder
                                .setStyle(Notification.BigTextStyle()
                                        .setBigContentTitle(getString(R.string.notifications_sync_failed))
                                        .bigText(getString(R.string.notifications_sync_failed_get_user_data) + "\n\n${exception.cause?.message}")
                                        .setSummaryText(exception.localizedMessage)
                                )
                                .setProgress(0, 0, false)
                                .setOngoing(false)
                                .setOnlyAlertOnce(false)
                                .setAutoCancel(false)
                        notificationManager.notify(notificationId, builder.build())
                    }

                    notifyStatus(progress = false, success = false)
                    return Result.failure(resultData)
                }

                val hasServerData = userData.data.hasAnyData()
                //No sync on client -> checking for unique SyncId
                if (scopeId == null)// && !hasServerData)
                {
                    for (table in syncSetup.tables) {
                        // Executing query to update all duplicated SyncId values
                        // SELECT SyncId FROM `{TABLE_NAME}` GROUP BY SyncId HAVING COUNT(*)>1
                        database.execSQL("UPDATE [${table.tableName}] SET SyncId=(select substr(u,1,8)||'-'||substr(u,9,4)||'-4'||substr(u,13,3)|| '-'||v||substr(u,17,3)||'-'||substr(u,21,12) from (select upper(hex(randomblob(16))) as u, substr('89ab',abs(random()) % 4 + 1, 1) as v, ROWID)) WHERE SyncId IN (SELECT SyncId FROM [${table.tableName}] GROUP BY SyncId HAVING COUNT(*)>1)")
                    }
                }
                if (scopeId == null && hasServerData) {
                    //Takes a lot of time
                    //Options:
                    // -get server changes
                    // -replace server with local data
                    // -process sync (may take several minutes)
                } else if (scopeId != null && !hasServerData && !userData.data.hasScope) {
                    //No data on server!!!
                    //Forcing sync to server
                    //Need to remove tracking and then sync. Otherwise "looks like there are no changes and nothing to send to server"
                    deleteMetaData = true
                }
            }
        }

        updateNotification(R.string.notifications_sync_progress, R.string.notifications_sync_progress_preparing_changes)
        val serverOrchestrator = WebClientOrchestrator(dotmimService, authHeader, object : Converter {
            override val key: String
                get() = "UserId"

            override fun beforeSerialize(row: SyncRow) {
                row["UserId"] = userId
            }

            override fun afterDeserialized(row: SyncRow) {
                row["UserId"] = null
            }
        })
        val clientProvider = SqliteSyncProvider(applicationContext, database.openHelper)
        val syncOptions = SyncOptions(useVerboseErrors = true)
        val agent = SyncAgent(clientProvider, serverOrchestrator, syncOptions, syncSetup)

        if (deleteMetaData) {
            agent.localOrchestrator.deleteMetadatas()
            agent.localOrchestrator.deprovision(EnumSet.of(SyncProvision.TrackingTable, SyncProvision.StoredProcedures, SyncProvision.Triggers, SyncProvision.ClientScope))
        }

        val scope = agent.localOrchestrator.getClientScope()

        val progress = object : Progress<ProgressArgs> {
            override fun report(value: ProgressArgs) {
                progressNotification((value.progressPercentage * 100).toInt(), value.context.syncStage.toMessage())
            }
        }

        var s1: SyncResult
        try {
            s1 = agent.synchronize(progress = if (!scope.isNewScope) progress else null)
            if (scope.isNewScope) {
                // Get local schema
                val schema = agent.localOrchestrator.getSchema(progress)
                // Resetting primary keys to force to use SyncId as primary key
                for (t in schema.tables) {
                    t.primaryKeys.clear()
                    t.primaryKeys.add("SyncId")
                }
                // Update all rows on the client side that does not have any tracking rows
                agent.localOrchestrator.updateUntrackedRows(schema, progress)
                s1 = agent.synchronize(progress = progress)
            }
        } catch (exception: Throwable) {
            CrashesHelper.logError(exception, "SynchronizationWorker.sync")

            if (exception is SocketTimeoutException) {
                networkErrorNotification(exception)
            } else {
                builder
                        .setStyle(Notification.BigTextStyle()
                                .setBigContentTitle(getString(R.string.notifications_sync_failed))
                                .bigText(getString(R.string.notifications_sync_failed_sync) + "\n\n${exception.cause?.message}")
                                .setSummaryText(exception.localizedMessage)
                        )
                        .setProgress(0, 0, false)
                        .setOngoing(false)
                        .setOnlyAlertOnce(false)
                        .setAutoCancel(false)
                notificationManager.notify(notificationId, builder.build())
            }

            notifyStatus(progress = false, success = false)
            return Result.failure(resultData)
        } finally {
            clientProvider.close()
        }

        finishNotification(s1)

        notifyStatus(progress = true, success = true)
        return Result.success(resultData)
    }

    private fun fillSyncSetup(syncSetup: SyncSetup) {
        syncSetup.tables.add(SetupTable("Account", "", SetupColumns().apply { addAll(arrayOf("AccountID", "Name", "Type", "CurrencyCurrencyID", "Description", "IsOpen", "Image", "AdditionalInfo", "Balance", "ConsiderBalance", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("AccountGroupPair", "", SetupColumns().apply { addAll(arrayOf("AccountGroupPairID", "ParentGroupAccountsGroupID", "AccountAccountID", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("AccountsGroup", "", SetupColumns().apply { addAll(arrayOf("AccountsGroupID", "Name", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("Budget", "", SetupColumns().apply { addAll(arrayOf("BudgetID", "Name", "Type", "AmountLimit", "Balance", "BalanceLastUpdate", "StartDate", "EndDate", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("BudgetAccount", "", SetupColumns().apply { addAll(arrayOf("BudgetAccountID", "ParentBudgetBudgetID", "AccountAccountID", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("BudgetCategory", "", SetupColumns().apply { addAll(arrayOf("BudgetCategoryID", "ParentBudgetBudgetID", "CategoryCategoryID", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("BudgetProject", "", SetupColumns().apply { addAll(arrayOf("BudgetProjectID", "ParentBudgetBudgetID", "ProjectProjectID", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("BudgetReceiver", "", SetupColumns().apply { addAll(arrayOf("BudgetReceiverID", "ParentBudgetBudgetID", "ReceiverReceiverID", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("Category", "", SetupColumns().apply { addAll(arrayOf("ParentCategoryCategoryID", "CategoryID", "Name", "FullName", "IsIncome", "Description", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("Currency", "", SetupColumns().apply { addAll(arrayOf("CurrencyID", "Name", "ISOCode", "Suffix", "IsPrefix", "Digits", "IsMain", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("CurrencyRate", "", SetupColumns().apply { addAll(arrayOf("ParentCurrencyCurrencyID", "RateID", "Date", "Rate", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("HistoryScheduledSplit", "", SetupColumns().apply { addAll(arrayOf("HistorySplitID", "ParentTransactionHistoryScheduleID", "CategoryCategoryID", "ProjectProjectID", "Amount", "Memo", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("HistoryScheduledTransaction", "", SetupColumns().apply { addAll(arrayOf("HistoryScheduleID", "EditMode", "ProcessingDate", "ParentScheduledTransactionID", "ReceiverReceiverID", "Date", "AccountAccountID", "Amount", "CategoryCategoryID", "ProjectProjectID", "IsConfirmed", "Number", "Memo", "Contact", "OtherTransactionHistoryScheduleID", "Type", "RepeatPeriod", "RepeatCount", "NextPayDate", "PayedCount", "WorkingDaysOnly", "ExecuteAutomatically", "GenerateNumber", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("Option", "", SetupColumns().apply { addAll(arrayOf("OptionID", "Name", "Value", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("Project", "", SetupColumns().apply { addAll(arrayOf("ParentProjectProjectID", "ProjectID", "Name", "FullName", "Description", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("Receiver", "", SetupColumns().apply { addAll(arrayOf("ReceiverID", "Name", "Description", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("ScheduledSplit", "", SetupColumns().apply { addAll(arrayOf("ParentTransactionScheduleID", "CategoryCategoryID", "ProjectProjectID", "SplitID", "Memo", "Amount", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("ScheduledTransaction", "", SetupColumns().apply { addAll(arrayOf("ScheduleID", "ReceiverReceiverID", "Date", "AccountAccountID", "Amount", "CategoryCategoryID", "ProjectProjectID", "IsConfirmed", "Number", "Memo", "Contact", "OtherTransactionScheduleID", "Type", "RepeatPeriod", "RepeatCount", "NextPayDate", "PayedCount", "WorkingDaysOnly", "ExecuteAutomatically", "GenerateNumber", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("Split", "", SetupColumns().apply { addAll(arrayOf("ParentTransactionTransactionID", "CategoryCategoryID", "ProjectProjectID", "SplitID", "Memo", "Amount", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("Tags", "", SetupColumns().apply { addAll(arrayOf("Id", "Name", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("TagTransaction", "", SetupColumns().apply { addAll(arrayOf("Id", "TagId", "TransactionId", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("Transaction", "", SetupColumns().apply { addAll(arrayOf("TransactionID", "ReceiverReceiverID", "Date", "AccountAccountID", "Amount", "CategoryCategoryID", "ProjectProjectID", "IsConfirmed", "Number", "Memo", "Contact", "OtherTransactionTransactionID", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("TransactionImage", "", SetupColumns().apply { addAll(arrayOf("TransactionImageID", "ParentTransactionTransactionID", "Image", "Note", "UserId", "SyncId")) }))
        syncSetup.tables.add(SetupTable("TransactionLocation", "", SetupColumns().apply { addAll(arrayOf("TransactionLocationID", "ParentTransactionTransactionID", "Latitude", "Longitude", "Altitude", "Accuracy", "AltitudeAccuracy", "Source", "UserId", "SyncId")) }))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = getString(R.string.notifications_sync_channel_name)
            val descriptionText = getString(R.string.notifications_sync_channel_description)
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance)
            channel.setShowBadge(false)
            channel.description = descriptionText
            // Register the channel with the system
            val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(messageId: Int, subId: Int = 0) {
        builder
                .setContentText(getString(messageId))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
        if (subId != 0)
            builder.setSubText(getString(subId))
        notificationManager.notify(notificationId, builder.build())
    }

    private fun progressNotification(progress: Int, subMessage: String = "") {
        builder
                .setProgress(100, progress, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
        if (subMessage.isNotBlank())
            builder.setContentText(subMessage)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun finishNotification(syncResult: SyncResult) {
        builder
                .setStyle(
                        Notification.BigTextStyle()
                                .setBigContentTitle(getString(R.string.notifications_sync_done))
                                .bigText(getString(
                                        R.string.notifications_sync_changes,
                                        syncResult.totalChangesUploaded,
                                        syncResult.totalChangesDownloaded,
                                        syncResult.totalChangesApplied,
                                        syncResult.totalResolvedConflicts
                                ))
                                .setSummaryText(getString(R.string.notifications_sync_duration, syncResult.durationString))
                )
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun authErrorNotification() {
        // Create an Intent for the activity you want to start
        val resultIntent = Intent(applicationContext, MainActivity::class.java).apply {
            putExtra(MainActivity.SIGN_IN_ID, true)
        }
        // Create the TaskStackBuilder and add the intent, which inflates the back stack
        val stackBuilder = TaskStackBuilder.create(applicationContext)
        stackBuilder.addNextIntentWithParentStack(resultIntent)
        // Get the PendingIntent containing the entire back stack
        val resultPendingIntent = stackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT)

        builder
                .setStyle(Notification.BigTextStyle()
                        .setBigContentTitle(getString(R.string.notifications_sync_failed))
                        .bigText(getString(R.string.notifications_sync_failed_auth))
                        .setSummaryText(getString(R.string.notifications_sync_failed_auth_click))
                )
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(false)
                .setContentIntent(resultPendingIntent)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun licenseErrorNotification(userId: String, error: String, validity: Validity) {
        // Create an Intent for the activity you want to start
        val resultIntent = Intent(applicationContext, MainActivity::class.java).apply {
            putExtra(MainActivity.SUPPORT_REQUEST_ID, "LicenseInvalid")
            putExtra("UserId", userId)
            putExtra("Error", "$error. License validity is $validity")
        }
        // Create the TaskStackBuilder and add the intent, which inflates the back stack
        val stackBuilder = TaskStackBuilder.create(applicationContext)
        stackBuilder.addNextIntentWithParentStack(resultIntent)
        // Get the PendingIntent containing the entire back stack
        val resultPendingIntent = stackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT)
        builder
                .setStyle(Notification.BigTextStyle()
                        .setBigContentTitle(getString(R.string.notifications_sync_failed))
                        .bigText(getString(R.string.notifications_sync_failed_license_check))
                        .setSummaryText(getString(R.string.notifications_sync_failed_license_check_license_invalid))
                )
                .addAction(R.drawable.ic_support_black_24, getString(R.string.prefs_sync_support_request), resultPendingIntent)
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(false)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun noLicenseErrorNotification(userId: String, error: String, hasLicense: Boolean) {
        // Create an Intent for the activity you want to start
        val resultIntent = Intent(applicationContext, MainActivity::class.java).apply {
            putExtra(MainActivity.SUPPORT_REQUEST_ID, "BackgroundSync")
            putExtra("UserId", userId)
            putExtra("Error", error)
        }
        // Create the TaskStackBuilder and add the intent, which inflates the back stack
        val stackBuilder = TaskStackBuilder.create(applicationContext)
        stackBuilder.addNextIntentWithParentStack(resultIntent)
        // Get the PendingIntent containing the entire back stack
        val supportPendingIntent = stackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT)

        val purchaseIntent = Intent(applicationContext, SettingsActivity::class.java).apply {
            putExtra("navigateTo", "sync_preferences")
            putExtra("action", "ResetLicense")
        }
        // Create the TaskStackBuilder and add the intent, which inflates the back stack
        val purchaseStackBuilder = TaskStackBuilder.create(applicationContext)
        purchaseStackBuilder.addNextIntentWithParentStack(purchaseIntent)
        // Get the PendingIntent containing the entire back stack
        val purchasePendingIntent = purchaseStackBuilder.getPendingIntent(0, PendingIntent.FLAG_UPDATE_CURRENT)

        builder
                .setStyle(Notification.BigTextStyle()
                        .setBigContentTitle(getString(R.string.notifications_sync_failed))
                        .bigText(getString(if (hasLicense) R.string.notifications_sync_failed_license_check else R.string.notifications_sync_failed_license_check_no_license))
                        .setSummaryText(getString(R.string.notifications_sync_failed_license_check_license_invalid))
                )
                .addAction(R.drawable.ic_shopping_cart_black_24dp, getString(R.string.prefs_sync_buy_description), purchasePendingIntent)
                .addAction(R.drawable.ic_support_black_24, getString(R.string.prefs_sync_support_request), supportPendingIntent)
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(false)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun networkErrorNotification(exception: Throwable) {
        builder
                .setStyle(Notification.BigTextStyle()
                        .setBigContentTitle(getString(R.string.notifications_sync_failed))
                        .bigText(getString(R.string.notifications_sync_failed_network_issue))
                        .setSummaryText(exception.localizedMessage)
                )
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(false)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun SyncStage.toMessage(): String =
            when (this) {
                SyncStage.None -> "None"
                SyncStage.SchemaReading -> "Reading schema"
                SyncStage.Provisioning -> "Creating service tables"
                SyncStage.Deprovisioning -> "Deleting service tables"
                SyncStage.ChangesSelecting -> "Getting changed data"
                SyncStage.ChangesApplying -> "Applying new changes"
                SyncStage.Migrating -> "Migrating database version"
                SyncStage.MetadataCleaning -> "Removing service data"
                else -> this.toString()
            }

    companion object {
        const val JOB_UNIQUE_NAME = "databaseFullSync"
        private const val CHANNEL_ID = "database_full_sync_channel"
        private val TAG = SynchronizationWorker::class.java.simpleName

        fun launchOnce(context: Context, userId: String = "", authHeader: String = "") {
            val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            val syncRequest = OneTimeWorkRequest.Builder(SynchronizationWorker::class.java)
                    .setConstraints(constraints)
                    .addTag(JOB_UNIQUE_NAME)
                    .setInputData(
                            Data.Builder()
                                    .putString("UserId", userId)
                                    .putString("AuthHeader", authHeader)
                                    .build()
                    )
                    .build()
            WorkManager.getInstance(context).enqueueUniqueWork(JOB_UNIQUE_NAME, ExistingWorkPolicy.REPLACE, syncRequest)
        }
    }
}
