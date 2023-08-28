package ru.alexeystarchikov.moneywallet.helpers

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.accountsWidget.AccountsBalanceWidget
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidget
import ru.alexeystarchikov.moneywallet.Reports.widget.ReportWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.accounts.accountWidget.updateAllAccountWidgets

object WidgetHelper {
    @JvmStatic
    fun updateAllWidgets(context: Context?, updateAccounts: Boolean = false) {
        if (context == null) return

        //AccountBalance widgets
        var ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, AccountsBalanceWidget::class.java))
        if (ids.isNotEmpty()) {
            val intent = Intent(context, AccountsBalanceWidget::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        //Report widgets
        ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, ReportWidget::class.java))
        for (id in ids) {
            ReportWidgetConfigureActivity.launchReportUpdater(context, id)
        }

        //Account widgets
        if (updateAccounts) {
            CoroutineScope(Dispatchers.IO).launch {
                context.updateAllAccountWidgets()
            }
        }
    }

    @JvmStatic
    fun updateAccountsBalanceWidget(context: Context?, widgetId: Int) {
        if (context == null) return
        val intent = Intent(context, AccountsBalanceWidget::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        context.sendBroadcast(intent)
    }
}
