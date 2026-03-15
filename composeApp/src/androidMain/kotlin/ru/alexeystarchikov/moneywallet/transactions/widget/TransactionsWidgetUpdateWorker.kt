package ru.alexeystarchikov.moneywallet.transactions.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.SqlParameters
import ru.alexeystarchikov.moneywallet.dao.createTransactionsDetailsQuery
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.Uuid

@OptIn(FormatStringsInDatetimeFormats::class)
class TransactionsWidgetUpdateWorker(
    context: Context,
    workerParams: WorkerParameters,
    private val database: IMoneyWalletDatabase,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor,
    private val platform: Platform
) : CoroutineWorker(context, workerParams) {
    override suspend fun doWork(): Result {
        val manager = GlanceAppWidgetManager(applicationContext)
        val glanceIds = manager.getGlanceIds(TransactionsWidget::class.java)

        val transactions = database.transactionDao.getTransactionsDetailsList(
            database.transactionDao.createTransactionsDetailsQuery(
                "SELECT TransactionID FROM `Transaction` ORDER BY Date DESC LIMIT 30",
                SqlParameters()
            )
        ).first()

        val dateFormat = transactionPrefsAccessor.dateFormatFlow.first().let { fmt ->
            LocalDateTime.Format { byUnicodePattern(fmt) }
        }
        val timeFormat =
            LocalDateTime.Format { byUnicodePattern(transactionPrefsAccessor.timeFormat) }
        val dateProvider: ((LocalDateTime) -> String) = { it.format(dateFormat) }
        val timeProvider: ((LocalDateTime) -> String) =
            if (transactionPrefsAccessor.showTimeFlow.first()) { date ->
                timeFormat.format(date)
            } else { _ -> "" }
        val currentYear = currentLocalDateTime().year
        val yearProvider: ((LocalDateTime) -> Int?) = {
            val yearValue = it.year
            if (yearValue != currentYear)
                yearValue
            else
                null
        }

        val fields = transactionPrefsAccessor.transactionTemplateFieldsFlow.first()
        val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
        val hasProjectField = fields.contains(TransactionTemplateFields.Project)
        val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
        val hasTagsField = fields.contains(TransactionTemplateFields.Tags)
        val preserveDecimals = transactionPrefsAccessor.preserveDecimalsFlow.first()

        val models = transactions.map {
            it.currency.setPreserveDecimals(preserveDecimals)
            TransactionUiModel.DataUiModel.from(
                it,
                it.transaction.amount.formatWith(platform, it.currency, preserveDecimals),
                yearProvider,
                dateProvider,
                timeProvider,
                hasReceiver = hasReceiverField,
                hasProject = hasProjectField,
                hasMemo = hasMemoField,
                hasTags = hasTagsField
            )
        }

        val widget = TransactionsWidget()

        try {
            glanceIds.forEach { glanceId ->
                updateAppWidgetState(applicationContext, glanceId) { preferences ->
                    preferences[TransactionsWidget.TRANSACTIONS_KEY] =
                        Json.encodeToString(models)
                }
            }

            widget.updateAll(applicationContext)

            return Result.success()
        } catch (e: Throwable) {
            CrashesHelper.logError(e, "TransactionsWidgetUpdateWorker")
            return Result.failure(Data.Builder().putString("message", e.message).build())
        }
    }

    companion object {
        private const val JOB_UNIQUE_NAME = "transactions_widget_update_task"

        fun launchOnce(context: Context) {
            val request = OneTimeWorkRequest.Builder(TransactionsWidgetUpdateWorker::class.java)
                .addTag(JOB_UNIQUE_NAME)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    JOB_UNIQUE_NAME + Uuid.new().toString(),
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    request
                )
        }
    }
}
