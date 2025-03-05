package ru.alexeystarchikov.moneywallet.reports.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback

class OpenReportAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("mwapp://report-details/${parameters[TYPE]}?configName=${parameters[CONFIG]}")
        ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        context.startActivity(browserIntent)
    }

    companion object {
        val TYPE = ActionParameters.Key<String>("type")
        val CONFIG = ActionParameters.Key<String>("config")
    }
}