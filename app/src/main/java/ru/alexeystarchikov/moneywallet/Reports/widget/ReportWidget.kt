package ru.alexeystarchikov.moneywallet.Reports.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity
import java.io.File

class ReportWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val file = File(context.filesDir, "$widgetId.png")

        var bitmap: Bitmap? = null

        provideContent {
            if (file.exists()) {
                bitmap = BitmapFactory.decodeFile(file.path)
            }

            val name = currentState(key = NAME_KEY) ?: ""
            Log.d("", "provideContent $id $name")

            GlanceTheme {
                Log.d("", "GlanceTheme $id")
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .clickable(
                                actionStartActivity<ReportsActivity>(
                                    actionParametersOf(
                                        ActionParameters.Key<Int>(AppWidgetManager.EXTRA_APPWIDGET_ID) to widgetId,
                                    )
                                )
                            )
                    ) {
                        Image(
                            modifier = GlanceModifier.defaultWeight(),
                            provider = ImageProvider(bitmap!!),
                            contentDescription = null
                        )

                        Text(
                            modifier = GlanceModifier.fillMaxWidth(),
                            text = name,
                            maxLines = 1,
                            style = TextStyle(fontSize = 12.sp, textAlign = TextAlign.Center)
                        )
                    }

                    Image(
                        modifier = GlanceModifier
                            .size((25 + 8).dp)
                            .clickable(
                                actionStartActivity<ReportWidgetConfigureActivity>(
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

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        super.onDelete(context, glanceId)

        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val file = File(context.filesDir, "$widgetId.png")
        if (file.exists())
            file.delete()
    }

    companion object {
        val CONFIG_KEY = stringPreferencesKey("CONFIG_KEY")
        val CLASS_KEY = stringPreferencesKey("CLASS_KEY")
        val NAME_KEY = stringPreferencesKey("NAME_KEY")
        val VIEW_TYPE_KEY = intPreferencesKey("VIEW_TYPE_KEY")
        val BACKGROUND_COLOR_KEY = intPreferencesKey("BACKGROUND_COLOR_KEY")
    }
}
