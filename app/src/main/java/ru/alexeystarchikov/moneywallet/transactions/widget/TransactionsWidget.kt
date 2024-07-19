package ru.alexeystarchikov.moneywallet.transactions.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.asString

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
        val localContext = LocalContext.current

        Scaffold(
            modifier = GlanceModifier.fillMaxSize(),
            titleBar = {
                Text(
                    modifier = GlanceModifier.padding(start = 16.dp),
                    text = localContext.getString(R.string.prefs_transactions),
                    style = TextStyle(fontSize = 16.sp)
                )
            }
        ) {
            LazyColumn(GlanceModifier.fillMaxSize()) {
                if (transactions.isNullOrEmpty()) {
                    item {
                        Text(
                            localContext.getString(
                                if (transactions == null)
                                    R.string.transactions_widget_loading
                                else
                                    R.string.account_details_no_transactions
                            )
                        )
                    }
                } else {
                    items(
                        items = transactions,
                        itemId = { it.id.leastSignificantBits xor it.id.mostSignificantBits }
                    ) {
                        TransactionItem(
                            item = it,
                            onClick = actionRunCallback<EditTransactionAction>(
                                actionParametersOf(EditTransactionAction.TRANSACTION_ID to it.id.asString())
                            )
                        )
                    }
                    item {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Button(
                                text = localContext.getString(R.string.transactions_widget_see_more),
                                onClick = actionRunCallback<ViewAllTransactionsAction>()
                            )
                        }
                    }
                }
            }
        }
    }

    companion object {
        val TRANSACTIONS_KEY = stringPreferencesKey("TRANSACTIONS")
    }
}