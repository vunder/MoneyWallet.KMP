package ru.alexeystarchikov.moneywallet.Reports.Widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

import java.io.File;

import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportPresenter;
import ru.alexeystarchikov.moneywallet.Reports.ReportsActivity;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class ReportWidget extends AppWidgetProvider {
    @Override
    public void onReceive(Context context, Intent intent) {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        if (!StringUtils.textChanged(intent.getAction(), AppWidgetManager.ACTION_APPWIDGET_UPDATE)) {
            int[] appWidgetIds = appWidgetManager.getAppWidgetIds(new ComponentName(context, this.getClass()));
            for (int appWidgetId : appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId);
            }
        }
        super.onReceive(context, intent);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        // There may be multiple widgets active, so update all of them
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            ReportWidgetConfigureActivity.remove(context, appWidgetId);
        }
        super.onDeleted(context, appWidgetIds);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager, int appWidgetId, Bundle newOptions) {
        ReportWidgetConfigureActivity.save(context, appWidgetId, newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH), newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT));
        ReportWidgetConfigureActivity.launchReportUpdater(context, appWidgetId);
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions);
    }

    @Override
    public void onDisabled(Context context) {
        ReportWidgetConfigureActivity.removePreferences(context);
    }

    private void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        // Instantiate the RemoteViews object for the app widget layout.
        RemoteViews remoteViews = new RemoteViews(context.getPackageName(), R.layout.report_widget);

        ReportPresenter reportPresenter = ReportWidgetConfigureActivity.load(context, appWidgetId);
        if (reportPresenter != null) {
            remoteViews.setTextViewText(R.id.report_widget_title, reportPresenter.Name);
            File file = new File(context.getFilesDir(), appWidgetId + ".png");
            if (file.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(file.getPath());
                remoteViews.setImageViewBitmap(R.id.report_widget_image, bitmap);
            }
        }

        //
        // Do additional processing specific to this app widget...
        //
        // Configure button click
        Intent configureIntent = new Intent(context, ReportWidgetConfigureActivity.class);
        configureIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, appWidgetId, configureIntent, 0);
        remoteViews.setViewVisibility(R.id.report_widget_configure, View.VISIBLE);
        remoteViews.setOnClickPendingIntent(R.id.report_widget_configure, pendingIntent);

        //Widget click
        Intent intent = new Intent(context, ReportsActivity.class);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        PendingIntent openReportIntent = PendingIntent.getActivity(context, appWidgetId, intent, 0);
        remoteViews.setOnClickPendingIntent(R.id.layout, openReportIntent);

        appWidgetManager.updateAppWidget(appWidgetId, remoteViews);
    }
}
