package ru.alexeystarchikov.moneywallet.Reports.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportsScreen

class OpenReportAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val widgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("mwapp://${ReportsScreen.ReportScreen.fromWidget(widgetId)}")
        ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(browserIntent)
    }
}