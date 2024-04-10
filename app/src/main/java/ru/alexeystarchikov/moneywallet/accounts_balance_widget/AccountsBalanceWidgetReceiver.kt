package ru.alexeystarchikov.moneywallet.accounts_balance_widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class AccountsBalanceWidgetReceiver: GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AccountsBalanceWidget()
}
