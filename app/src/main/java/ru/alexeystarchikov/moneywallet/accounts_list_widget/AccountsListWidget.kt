package ru.alexeystarchikov.moneywallet.accounts_list_widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts_list_widget.domain.AccountModel

class AccountsListWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val json = currentState(key = ACCOUNTS_LIST_KEY)
            if (json.isNullOrBlank())
                return@provideContent

            val accounts = Json.decodeFromString<List<AccountModel>>(json)
            val color = currentState(key = BACKGROUND_COLOR_KEY)

//            GlanceTheme.colors.onPrimary.getColor(LocalContext.current).let { color ->
//                Color(color.red, color.green, color.blue, 0.7f)
//            }
            val widgetId = GlanceAppWidgetManager(LocalContext.current).getAppWidgetId(id)
            val backgroundColor = remember(color) {
                if (color == null)
                    Color.Transparent
                else
                    Color(color)
            }

            GlanceTheme {
                Column(GlanceModifier.fillMaxSize().background(backgroundColor)) {
                    Box(
                        modifier = GlanceModifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopEnd
                    ) {

                        AccountsContent(accounts = accounts)

                        Image(
                            modifier = GlanceModifier
                                .size((25+8).dp)
                                .clickable(
                                    actionStartActivity<AccountsListConfigureActivity>(
                                        actionParametersOf(
                                            ActionParameters.Key<Int>(AppWidgetManager.EXTRA_APPWIDGET_ID) to widgetId,
                                        )
                                    )
                                )
                                .padding(top = 4.dp, end = 4.dp),
                            provider = ImageProvider(R.drawable.ic_settings_black_24dp),
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }

    companion object {
        val ACCOUNTS_LIST_KEY = stringPreferencesKey("ACCOUNTS_LIST_KEY")
        val BACKGROUND_COLOR_KEY = intPreferencesKey("BACKGROUND_COLOR_KEY")
    }
}
