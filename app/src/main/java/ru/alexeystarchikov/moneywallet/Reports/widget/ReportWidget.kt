package ru.alexeystarchikov.moneywallet.Reports.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity
import java.io.File

class ReportWidget : AppWidgetProvider() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (intent!!.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            val appWidgetIds = appWidgetManager.getAppWidgetIds(ComponentName(context!!, this.javaClass))
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context?, appWidgetManager: AppWidgetManager?, appWidgetIds: IntArray?) {
        // There may be multiple widgets active, so update all of them
        for (appWidgetId in appWidgetIds!!) {
            updateAppWidget(context!!, appWidgetManager!!, appWidgetId)
        }
    }

    override fun onDeleted(context: Context?, appWidgetIds: IntArray?) {
        for (appWidgetId in appWidgetIds!!) {
            ReportWidgetConfigureActivity.remove(context!!, appWidgetId)
        }
        super.onDeleted(context, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(context: Context?, appWidgetManager: AppWidgetManager?, appWidgetId: Int, newOptions: Bundle?) {
        ReportWidgetConfigureActivity.save(context!!, appWidgetId, newOptions!!.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH), newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT))
        ReportWidgetConfigureActivity.launchReportUpdater(context, appWidgetId)
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onDisabled(context: Context?) {
        ReportWidgetConfigureActivity.removePreferences(context!!)
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        // Instantiate the RemoteViews object for the app widget layout.
        val remoteViews = RemoteViews(context.packageName, R.layout.report_widget)
        val reportPresenter = ReportWidgetConfigureActivity.load(context, appWidgetId)
        if (reportPresenter != null) {
            remoteViews.setTextViewText(R.id.report_widget_title, reportPresenter.Name)
            val file = File(context.filesDir, "$appWidgetId.png")
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.path)
                remoteViews.setImageViewBitmap(R.id.report_widget_image, bitmap)
            }
        }

        //
        // Do additional processing specific to this app widget...
        //
        // Configure button click
        val configureIntent = Intent(context, ReportWidgetConfigureActivity::class.java)
        configureIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        val pendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId,
            configureIntent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )
        remoteViews.setViewVisibility(R.id.report_widget_configure, View.VISIBLE)
        remoteViews.setOnClickPendingIntent(R.id.report_widget_configure, pendingIntent)

        //Widget click
        val intent = Intent(context, ReportsActivity::class.java)
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        val openReportIntent = PendingIntent.getActivity(
            context,
            appWidgetId,
            intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )
        remoteViews.setOnClickPendingIntent(R.id.layout, openReportIntent)
        appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
    }
}
