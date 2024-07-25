package ru.alexeystarchikov.moneywallet.helpers

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidget
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.updateAllAccountWidgets
import ru.alexeystarchikov.moneywallet.accounts_list_widget.AccountsListUpdateWorker
import ru.alexeystarchikov.moneywallet.transactions.widget.TransactionsWidgetUpdateWorker

object WidgetHelper {
    @JvmStatic
    fun updateAllWidgets(context: Context?, updateAccounts: Boolean = false) {
        if (context == null) return

        // AccountBalance widgets
        AccountsListUpdateWorker.launchOnce(context)

        // Report widgets
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, ReportWidget::class.java))
        for (id in ids) {
            ReportWidgetConfigureActivity.launchReportUpdater(context, id)
        }

        // Account widgets
        if (updateAccounts) {
            CoroutineScope(Dispatchers.IO).launch {
                context.updateAllAccountWidgets()
            }
        }

        // Transactions widget
        TransactionsWidgetUpdateWorker.launchOnce(context)
    }
}
