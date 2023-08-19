package ru.alexeystarchikov.moneywallet.accounts.accountWidget

import android.content.Context
import androidx.appcompat.app.AppCompatActivity
import ru.alexeystarchikov.moneywallet.accountsWidget.AccountsBalanceWidget
import ru.alexeystarchikov.moneywallet.accountsWidget.AccountsBalanceWidgetConfigureActivity
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import java.util.UUID

object Prefs {
    private val PREFS_NAME = AccountWidget::class.java.canonicalName
    private const val PREF_PREFIX_ACCOUNT = "account_"

    fun saveAccountId(context: Context, appWidgetId: Int, accountId: UUID) {
        context.getSharedPreferences(PREFS_NAME, AppCompatActivity.MODE_PRIVATE)
            .edit()
            .putUUID(PREF_PREFIX_ACCOUNT + appWidgetId, accountId)
            .apply()
    }

    fun loadAccountId(context: Context, appWidgetId: Int): UUID =
        context.getSharedPreferences(PREFS_NAME, AppCompatActivity.MODE_PRIVATE)
            .getUUID(PREF_PREFIX_ACCOUNT + appWidgetId)
}