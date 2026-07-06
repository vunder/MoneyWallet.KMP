package ru.alexeystarchikov.moneywallet.application

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.AccountWidget
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.saveAccount
import ru.alexeystarchikov.moneywallet.accounts_list_widget.AccountsListUpdateWorker
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.reports.widget.ReportWidget
import ru.alexeystarchikov.moneywallet.reports.widget.ReportWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.reports.widget.ReportWidgetReceiver
import ru.alexeystarchikov.moneywallet.transactions.widget.TransactionsWidgetUpdateWorker
import java.util.Date
import kotlin.uuid.Uuid

class AndroidWidgetHelper(private val context: Context) : WidgetHelper {
    override suspend fun updateAllWidgets(updateAccounts: Boolean) {
        // AccountBalance widgets
        AccountsListUpdateWorker.launchOnce(context)

        // Report widgets
        val manager = GlanceAppWidgetManager(context)
        val widget = ReportWidget()
        val glanceIds = manager.getGlanceIds(widget.javaClass)
        val ids = glanceIds.map { manager.getAppWidgetId(it) }
        for (id in ids) {
            ReportWidgetConfigureActivity.launchReportUpdater(context, id)
        }

        // Account widgets
        if (updateAccounts) {
            updateAllAccountWidgets()
        }

        // Transactions widget
        TransactionsWidgetUpdateWorker.launchOnce(context)
    }

    override suspend fun updateAllAccountWidgets() {
        val manager = GlanceAppWidgetManager(context)
        val widget = AccountWidget()
        val glanceIds = manager.getGlanceIds(widget.javaClass)
        glanceIds.forEach { glanceId ->
            updateAppWidgetState(context, glanceId) {
                it[longPreferencesKey("date")] = Date().time
            }
        }
        AccountWidget().updateAll(context)
    }

    override suspend fun updateAccountWidgets(
        accounts: List<Account>,
        currencies: Map<Uuid, Currency>
    ) {
        Log.d("account widget", "updateAll")
        val manager = GlanceAppWidgetManager(context)
        val widget = AccountWidget()
        val glanceIds = manager.getGlanceIds(widget.javaClass)
        glanceIds.forEach { glanceId ->
            val id = widget.getAppWidgetState<Preferences>(
                context,
                glanceId
            )[AccountWidget.ACCOUNT_ID_KEY]?.toUUID() ?: emptyGuid()
            if (id.isNotEmpty())
                accounts.firstOrNull { it.id == id }?.let { data ->
                    updateAppWidgetState(context, glanceId) {
                        it.saveAccount(data, currencies[data.id] ?: Currency.UNKNOWN)
                    }
                    widget.update(context, glanceId)
                }
        }
    }

    override suspend fun updateAccountWidget(account: Account, currency: Currency) {
        Log.d("account widget", "update some")
        val manager = GlanceAppWidgetManager(context)
        val widget = AccountWidget()
        val glanceIds = manager.getGlanceIds(widget.javaClass)
        glanceIds.forEach { glanceId ->
            val id = widget.getAppWidgetState<Preferences>(
                context,
                glanceId
            )[AccountWidget.ACCOUNT_ID_KEY]?.toUUID() ?: emptyGuid()
            if (id.isNotEmpty() && account.id == id) {
                updateAppWidgetState(context, glanceId) {
                    it.saveAccount(account, currency)
                }
                widget.update(context, glanceId)
            }
        }
    }

    override suspend fun updateAccountsListWidget() {
        AccountsListUpdateWorker.launchOnce(context)
    }

    override suspend fun updateTransactionsWidget() {
        TransactionsWidgetUpdateWorker.launchOnce(context)
    }
}
