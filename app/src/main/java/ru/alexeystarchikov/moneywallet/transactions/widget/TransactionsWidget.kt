package ru.alexeystarchikov.moneywallet.transactions.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel

class TransactionsWidget : GlanceAppWidget() {
    //    override val sizeMode: SizeMode
//        get() = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val rawData = currentState(key = TRANSACTIONS_KEY)
            if (rawData.isNullOrBlank())
                TransactionsWidgetUpdateWorker.launchOnce(context)

            val transactions = if (rawData.isNullOrBlank())
                null
            else
                Json.decodeFromString<List<TransactionUiModel.DataUiModel>>(rawData)

            GlanceTheme {
                WidgetContent(transactions)
            }
        }
    }

    @Composable
    private fun WidgetContent(transactions: List<TransactionUiModel.DataUiModel>?) {
        Scaffold(
            modifier = GlanceModifier.fillMaxSize(),
            titleBar = {
                Text(
                    modifier = GlanceModifier.padding(start = 16.dp),
                    text = LocalContext.current.getString(R.string.prefs_transactions),
                    style = TextStyle(fontSize = 16.sp)
                )
            }
        ) {
            LazyColumn(GlanceModifier.fillMaxSize()) {
                if (transactions.isNullOrEmpty()) {
                    item {
                        Text(
                            if (transactions == null)
                                "Loading data..."
                            else
                                LocalContext.current.getString(R.string.account_details_no_transactions)
                        )
                    }
                } else {
                    items(transactions) {
                        TransactionItem(item = it)
                    }
                }
            }
        }
    }

    companion object {
        val TRANSACTIONS_KEY = stringPreferencesKey("TRANSACTIONS")
    }
}