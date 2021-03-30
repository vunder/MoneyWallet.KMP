package ru.alexeystarchikov.moneywallet.synchronization

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.work.WorkerParameters
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dotmim.sync.Progress
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncAgent
import ru.alexeystarchikov.moneywallet.dotmim.sync.SyncOptions
import ru.alexeystarchikov.moneywallet.dotmim.sync.args.ProgressArgs
import ru.alexeystarchikov.moneywallet.dotmim.sync.serialization.Converter
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncRow
import ru.alexeystarchikov.moneywallet.dotmim.sync.setup.*
import ru.alexeystarchikov.moneywallet.dotmim.sync.sqlite.SqliteSyncProvider
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.WebClientOrchestrator
import ru.alexeystarchikov.moneywallet.synchronization.data.service.DotmimServiceImpl
import kotlin.random.Random

class SynchronizationWorker(context: Context, workerParams: WorkerParameters) : BasicCoroutineWorker(context, workerParams) {
    private lateinit var builder: Notification.Builder
    private lateinit var notificationManager: NotificationManagerCompat
    private val notificationId = Random.nextInt()

    override suspend fun doWork(): Result {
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

        val userId = this.inputData.getString("UserId")

        val serverOrchestrator = WebClientOrchestrator(DotmimServiceImpl(), object : Converter {
            override val key: String
                get() = "UserId"

            override fun beforeSerialize(row: SyncRow) {
                row["UserId"] = userId
            }

            override fun afterDeserialized(row: SyncRow) {
                row["UserId"] = null
            }
        })
        val clientProvider = SqliteSyncProvider(applicationContext, "moneywallet", 10)
        val syncSetup = SyncSetup()
        fillSyncSetup(syncSetup)
        val syncOptions = SyncOptions(useVerboseErrors = true)
        val agent = SyncAgent(clientProvider, serverOrchestrator, syncOptions, syncSetup)
        val scope = agent.localOrchestrator.getClientScope()

        val progress = object : Progress<ProgressArgs> {
            override fun report(value: ProgressArgs) {
                progressNotification((value.progressPercentage * 100).toInt())
            }
        }

        var s1 = agent.synchronize(progress = progress)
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

        finishNotification(s1.toString())

        notifyStatus(progress = true, success = true)
        return Result.success(resultData)
    }

    private fun fillSyncSetup(syncSetup: SyncSetup) {
        syncSetup.tables.add(SetupTable("Account", "", SetupColumns().apply { addAll(arrayOf("AccountID", "Name", "Type", "CurrencyCurrencyID", "Description", "IsOpen", "Image", "AdditionalInfo", "Balance", "ConsiderBalance", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Account", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Account", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("AccountGroupPair", "", SetupColumns().apply { addAll(arrayOf("AccountGroupPairID", "ParentGroupAccountsGroupID", "AccountAccountID", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("AccountGroupPair", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("AccountGroupPair", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("AccountsGroup", "", SetupColumns().apply { addAll(arrayOf("AccountsGroupID", "Name", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("AccountsGroup", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("AccountsGroup", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("Budget", "", SetupColumns().apply { addAll(arrayOf("BudgetID", "Name", "Type", "AmountLimit", "Balance", "BalanceLastUpdate", "StartDate", "EndDate", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Budget", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Budget", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("BudgetAccount", "", SetupColumns().apply { addAll(arrayOf("BudgetAccountID", "ParentBudgetBudgetID", "AccountAccountID", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("BudgetAccount", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("BudgetAccount", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("BudgetCategory", "", SetupColumns().apply { addAll(arrayOf("BudgetCategoryID", "ParentBudgetBudgetID", "CategoryCategoryID", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("BudgetCategory", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("BudgetCategory", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("BudgetProject", "", SetupColumns().apply { addAll(arrayOf("BudgetProjectID", "ParentBudgetBudgetID", "ProjectProjectID", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("BudgetProject", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("BudgetProject", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("BudgetReceiver", "", SetupColumns().apply { addAll(arrayOf("BudgetReceiverID", "ParentBudgetBudgetID", "ReceiverReceiverID", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("BudgetReceiver", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("BudgetReceiver", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("Category", "", SetupColumns().apply { addAll(arrayOf("ParentCategoryCategoryID", "CategoryID", "Name", "FullName", "IsIncome", "Description", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Category", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Category", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("Currency", "", SetupColumns().apply { addAll(arrayOf("CurrencyID", "Name", "ISOCode", "Suffix", "IsPrefix", "Digits", "IsMain", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Currency", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Currency", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("CurrencyRate", "", SetupColumns().apply { addAll(arrayOf("ParentCurrencyCurrencyID", "RateID", "Date", "Rate", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("CurrencyRate", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("CurrencyRate", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("HistoryScheduledSplit", "", SetupColumns().apply { addAll(arrayOf("HistorySplitID", "ParentTransactionHistoryScheduleID", "CategoryCategoryID", "ProjectProjectID", "Amount", "Memo", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("HistoryScheduledSplit", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("HistoryScheduledSplit", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("HistoryScheduledTransaction", "", SetupColumns().apply { addAll(arrayOf("HistoryScheduleID", "EditMode", "ProcessingDate", "ParentScheduledTransactionID", "ReceiverReceiverID", "Date", "AccountAccountID", "Amount", "CategoryCategoryID", "ProjectProjectID", "IsConfirmed", "Number", "Memo", "Contact", "OtherTransactionHistoryScheduleID", "Type", "RepeatPeriod", "RepeatCount", "NextPayDate", "PayedCount", "WorkingDaysOnly", "ExecuteAutomatically", "GenerateNumber", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("HistoryScheduledTransaction", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("HistoryScheduledTransaction", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("Option", "", SetupColumns().apply { addAll(arrayOf("OptionID", "Name", "Value", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Option", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Option", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("Project", "", SetupColumns().apply { addAll(arrayOf("ParentProjectProjectID", "ProjectID", "Name", "FullName", "Description", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Project", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Project", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("Receiver", "", SetupColumns().apply { addAll(arrayOf("ReceiverID", "Name", "Description", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Receiver", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Receiver", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("ScheduledSplit", "", SetupColumns().apply { addAll(arrayOf("ParentTransactionScheduleID", "CategoryCategoryID", "ProjectProjectID", "SplitID", "Memo", "Amount", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("ScheduledSplit", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("ScheduledSplit", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("ScheduledTransaction", "", SetupColumns().apply { addAll(arrayOf("ScheduleID", "ReceiverReceiverID", "Date", "AccountAccountID", "Amount", "CategoryCategoryID", "ProjectProjectID", "IsConfirmed", "Number", "Memo", "Contact", "OtherTransactionScheduleID", "Type", "RepeatPeriod", "RepeatCount", "NextPayDate", "PayedCount", "WorkingDaysOnly", "ExecuteAutomatically", "GenerateNumber", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("ScheduledTransaction", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("ScheduledTransaction", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("Split", "", SetupColumns().apply { addAll(arrayOf("ParentTransactionTransactionID", "CategoryCategoryID", "ProjectProjectID", "SplitID", "Memo", "Amount", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Split", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Split", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("Tags", "", SetupColumns().apply { addAll(arrayOf("Id", "Name", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Tags", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Tags", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("TagTransaction", "", SetupColumns().apply { addAll(arrayOf("Id", "TagId", "TransactionId", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("TagTransaction", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("TagTransaction", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("Transaction", "", SetupColumns().apply { addAll(arrayOf("TransactionID", "ReceiverReceiverID", "Date", "AccountAccountID", "Amount", "CategoryCategoryID", "ProjectProjectID", "IsConfirmed", "Number", "Memo", "Contact", "OtherTransactionTransactionID", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("Transaction", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("Transaction", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("TransactionImage", "", SetupColumns().apply { addAll(arrayOf("TransactionImageID", "ParentTransactionTransactionID", "Image", "Note", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("TransactionImage", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("TransactionImage", "", "UserId", "userId"))
        })

        syncSetup.tables.add(SetupTable("TransactionLocation", "", SetupColumns().apply { addAll(arrayOf("TransactionLocationID", "ParentTransactionTransactionID", "Latitude", "Longitude", "Altitude", "Accuracy", "AltitudeAccuracy", "Source", "UserId", "SyncId")) }))
        syncSetup.filters.add(SetupFilter("TransactionLocation", "").apply {
            parameters.add(SetupFilterParameter("userId", "", "", DbType.String))
            wheres.add(SetupFilterWhere("TransactionLocation", "", "UserId", "userId"))
        })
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

    private fun updateNotification(messageId: Int) {
        builder
                .setContentText(getString(messageId))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun progressNotification(progress: Int) {
        builder
                .setProgress(100, progress, false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun finishNotification(status: String) {
        builder
                .setSubText(getString(R.string.notifications_sync_done))
                .setContentText(status)
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true)
        notificationManager.notify(notificationId, builder.build())
    }

    private fun errorNotification(messageId: Int) {
        builder
                .setContentText(getString(messageId))
                .setProgress(0, 0, false)
                .setOngoing(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true)
        notificationManager.notify(notificationId, builder.build())
    }

    companion object {
        const val JOB_UNIQUE_NAME = "databaseFullSync"
        private const val CHANNEL_ID = "database_full_sync_channel"
        private val TAG = SynchronizationWorker::class.java.simpleName
    }
}
