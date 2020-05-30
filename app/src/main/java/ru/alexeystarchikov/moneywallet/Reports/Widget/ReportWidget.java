package ru.alexeystarchikov.moneywallet.Reports.Widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.RemoteViews;

import ru.alexeystarchikov.moneywallet.Accounts.AccountDetailsActivity;
import ru.alexeystarchikov.moneywallet.AccountsWidget.AccountsBalanceWidgetConfigureActivity;
import ru.alexeystarchikov.moneywallet.AccountsWidget.AccountsWidgetService;
import ru.alexeystarchikov.moneywallet.R;

public class ReportWidget extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        // There may be multiple widgets active, so update all of them
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
//        super.onUpdate(context, appWidgetManager, appWidgetIds);
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        super.onDeleted(context, appWidgetIds);
    }

    private void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        // Instantiate the RemoteViews object for the app widget layout.
        RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.report_widget);

        //
        // Do additional processing specific to this app widget...
        //
        // Configure button click
        Intent configureIntent = new Intent(context, ReportWidgetConfigureActivity.class);
        configureIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, appWidgetId, configureIntent, 0);
        rv.setOnClickPendingIntent(R.id.report_widget_configure, pendingIntent);

        appWidgetManager.updateAppWidget(appWidgetId, rv);
    }
}
