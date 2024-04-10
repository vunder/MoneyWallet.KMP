package ru.alexeystarchikov.moneywallet.accounts_balance_widget

import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity

class AccountsBalanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val json = currentState(key = ACCOUNT_LIST_KEY)
            if (json.isNullOrBlank())
                return@provideContent

            val accounts = Json.decodeFromString<List<AccountModel>>(json)

            GlanceTheme {
                AccountsContent(accounts)
            }
        }
    }

    companion object {
        val ACCOUNT_LIST_KEY = stringPreferencesKey("ACCOUNT_LIST_KEY")
        private val ID_KEY = ActionParameters.Key<String>(AccountDetailsActivity.EXTRA_ACCOUNT_ID)
        private val TYPE_KEY =
            ActionParameters.Key<String>(AccountDetailsActivity.EXTRA_ACCOUNT_TYPE)
    }
}
