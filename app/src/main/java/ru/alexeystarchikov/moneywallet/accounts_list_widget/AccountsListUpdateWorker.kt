package ru.alexeystarchikov.moneywallet.accounts_list_widget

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
import com.benasher44.uuid.Uuid
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.accounts_list_widget.domain.AccountModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

@HiltWorker
class AccountsListUpdateWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val database: MoneyWalletDatabase
) : CoroutineWorker(context, workerParams) {
    override suspend fun doWork(): Result {
        val manager = GlanceAppWidgetManager(applicationContext)
        val glanceIds = manager.getGlanceIds(AccountsListWidget::class.java)
        val accounts = database.accountRepo.allWithBalance.first()
        val currencies = database.currencyRepo.observeAll.first().associateBy { it.id }
        val widget = AccountsListWidget()

        try {
            glanceIds.forEach { glanceId ->
                updateAppWidgetState(applicationContext, glanceId) { preferences ->
                    val json = preferences[AccountsListWidget.ACCOUNTS_LIST_KEY]
                    if (!json.isNullOrBlank()) {
                        val glanceAccounts = Json.decodeFromString<List<AccountModel>>(json)
                        val updatedAccounts = glanceAccounts.map { old ->
                            accounts.firstOrNull { it.id.asString() == old.id }
                                ?.let { new ->
                                    AccountModel(
                                        id = new.id.asString(),
                                        name = new.name,
                                        type = new.type,
                                        imageData = new.image
                                            ?.let { d -> Json.encodeToString(d) }
                                            ?: "",
                                        balance = (currencies[new.currencyId]
                                            ?: Currency.UNKNOWN).amountToText(
                                            new.balance ?: BigDecimal.ZERO
                                        )
                                    )
                                } ?: old
                        }
                        preferences[AccountsListWidget.ACCOUNTS_LIST_KEY] =
                            Json.encodeToString(updatedAccounts)
                    }
                }
            }

            widget.updateAll(applicationContext)

            return Result.success()
        } catch (e: Throwable) {
            CrashesHelper.logError(e, "AccountsListUpdateWorker")
            return Result.failure(Data.Builder().putString("message", e.message).build())
        }
    }

    companion object {
        private const val JOB_UNIQUE_NAME = "accounts_list_widget_update_task"

        fun launchOnce(context: Context) {
            val request = OneTimeWorkRequest.Builder(AccountsListUpdateWorker::class.java)
                .addTag(JOB_UNIQUE_NAME)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    JOB_UNIQUE_NAME + Uuid.randomUUID().toString(),
                    ExistingWorkPolicy.APPEND_OR_REPLACE,
                    request
                )
        }
    }
}
