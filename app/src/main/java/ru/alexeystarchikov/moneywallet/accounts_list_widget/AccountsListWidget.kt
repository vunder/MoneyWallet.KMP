package ru.alexeystarchikov.moneywallet.accounts_list_widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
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

            val widgetId = GlanceAppWidgetManager(LocalContext.current).getAppWidgetId(id)

            GlanceTheme {
                Column(GlanceModifier.fillMaxSize().background(GlanceTheme.colors.widgetBackground)) {
                    Box(
                        modifier = GlanceModifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopEnd
                    ) {

                        AccountsContent(accounts = accounts)

                        CircleIconButton(
                            imageProvider = ImageProvider(R.drawable.ic_settings_black_24dp),
                            contentDescription = null,
                            backgroundColor = GlanceTheme.colors.widgetBackground,
                            onClick = actionStartActivity<AccountsListConfigureActivity>(
                                actionParametersOf(
                                    ActionParameters.Key<Int>(AppWidgetManager.EXTRA_APPWIDGET_ID) to widgetId,
                                )
                            )
                        )
                    }
                }
            }
        }
    }

    companion object {
        val ACCOUNTS_LIST_KEY = stringPreferencesKey("ACCOUNTS_LIST_KEY")
    }
}
