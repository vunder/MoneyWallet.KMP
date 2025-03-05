package ru.alexeystarchikov.moneywallet.transactions.widget

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.GlanceWidgetTheme
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.ExperimentalUuidApi

class TransactionsWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val rawData = currentState(key = TRANSACTIONS_KEY)
            if (rawData.isNullOrBlank())
                TransactionsWidgetUpdateWorker.launchOnce(context)

            val transactions = if (rawData.isNullOrBlank())
                null
            else
                Json.decodeFromString<List<TransactionUiModel.DataUiModel>>(rawData)
                    .toImmutableList()

            GlanceWidgetTheme {
                WidgetContent(transactions)
            }
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    @Composable
    private fun WidgetContent(transactions: ImmutableList<TransactionUiModel.DataUiModel>?) {
        val localContext = LocalContext.current

        Scaffold(
            modifier = GlanceModifier.fillMaxSize(),
            titleBar = {
                Text(
                    modifier = GlanceModifier.padding(horizontal = 16.dp).fillMaxWidth(),
                    text = localContext.getString(R.string.prefs_transactions),
                    style = TextStyle(
                        fontSize = 16.sp,
                        color = GlanceTheme.colors.onSurface,
                        textAlign = TextAlign.Center
                    )
                )
            }
        ) {
            if (transactions.isNullOrEmpty()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
//                    modifier = GlanceModifier.fillMaxSize(),
                        text = localContext.getString(
                            if (transactions == null)
                                R.string.transactions_widget_loading
                            else
                                R.string.account_details_no_transactions
                        )
                    )
                }
            } else {
                val size = LocalSize.current
                val viewMode = remember(size.width) {
                    Log.d("", "size=$size")
                    if (size.width > 250.dp) {
                        ViewMode.Wide
                    } else if (size.width > 200.dp) {
                        ViewMode.Medium
                    } else if (size.width > 150.dp) {
                        ViewMode.Narrow
                    } else {
                        ViewMode.Slim
                    }
                }
                Log.d("", "viewMode=$viewMode")

                LazyColumn(GlanceModifier.fillMaxSize()) {
                    items(items = transactions) {
                        TransactionItem(
                            item = it,
                            viewMode = viewMode,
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