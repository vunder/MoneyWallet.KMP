package ru.alexeystarchikov.moneywallet.transactions.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

@HiltWorker
class TransactionsWidgetUpdateWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val database: MoneyWalletDatabase,
    private val transactionPrefsAccessor: TransactionPreferenceAccessor
) : CoroutineWorker(context, workerParams) {
    override suspend fun doWork(): Result {
        val manager = GlanceAppWidgetManager(applicationContext)
        val glanceIds = manager.getGlanceIds(TransactionsWidget::class.java)

        val transactions = database.transactionDao.getTransactionsDetailsList(
            database.transactionDao.createTransactionsDetailsQuery(
                "SELECT TransactionID FROM `Transaction` ORDER BY Date DESC LIMIT 30",
                emptyList()
            )
        ).first()

        val dateFormat = SimpleDateFormat(
            transactionPrefsAccessor.dateFormat,
            Locale.getDefault()
        )
        val timeFormat = SimpleDateFormat(
            transactionPrefsAccessor.timeFormat,
            Locale.getDefault()
        )
        val dateProvider: ((Date) -> String) = { dateFormat.format(it) }
        val timeProvider: ((Date) -> String) =
            if (transactionPrefsAccessor.showTime) { date ->
                timeFormat.format(date)
            } else { _ -> "" }
        val currentYear = YearMonth.now().year
        val yearProvider: ((LocalDate) -> Int?) = {
            val yearValue = it.year
            if (yearValue != currentYear)
                yearValue
            else
                null
        }
        val dayMonthProvider: ((Date) -> LocalDate) = {
            val calendar = Calendar.getInstance(Locale.getDefault()).apply {
                time = it
            }

            LocalDate.of(
                calendar[Calendar.YEAR],
                calendar[Calendar.MONTH] + 1,
                calendar[Calendar.DAY_OF_MONTH]
            )
        }

        val fields = transactionPrefsAccessor.transactionTemplateFields
        val hasReceiverField = fields.contains(TransactionTemplateFields.Receiver)
        val hasProjectField = fields.contains(TransactionTemplateFields.Project)
        val hasMemoField = fields.contains(TransactionTemplateFields.Memo)
        val hasTagsField = fields.contains(TransactionTemplateFields.Tags)
        val preserveDecimals = transactionPrefsAccessor.preserveDecimals

        val models = transactions.map {
            it.currency.setPreserveDecimals(preserveDecimals)
            TransactionUiModel.DataUiModel.from(
                it,
                dayMonthProvider,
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
                    JOB_UNIQUE_NAME + UUID.randomUUID().toString(),
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    request
                )
        }
    }
}