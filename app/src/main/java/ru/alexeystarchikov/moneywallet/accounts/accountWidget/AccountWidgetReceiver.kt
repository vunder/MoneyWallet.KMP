package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase

class AccountWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AccountWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val database = MoneyWalletDatabase.createInstance(context)
        (glanceAppWidget as AccountWidget).database = database
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }
}
