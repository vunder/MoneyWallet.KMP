package ru.alexeystarchikov.moneywallet.accounts_list_widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts_list_widget.domain.AccountModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.GlanceWidgetTheme
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
class AccountsListWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)

        provideContent {
            val json = currentState(key = ACCOUNTS_LIST_KEY)
            if (json.isNullOrBlank())
                return@provideContent

            val accounts = remember(json) { Json.decodeFromString<List<AccountModel>>(json) }

            GlanceWidgetTheme {
                Scaffold(
                    modifier = GlanceModifier.fillMaxSize()
                ) {
                    Box(
                        modifier = GlanceModifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopEnd
                    ) {

                        AccountsContent(accounts = accounts)

                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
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
    }

    companion object {
        val ACCOUNTS_LIST_KEY = stringPreferencesKey("ACCOUNTS_LIST_KEY")
    }
}
