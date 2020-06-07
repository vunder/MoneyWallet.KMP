package ru.alexeystarchikov.moneywallet.helpers;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import ru.alexeystarchikov.moneywallet.AccountsWidget.AccountsBalanceWidget;
import ru.alexeystarchikov.moneywallet.Reports.Widget.ReportWidget;
import ru.alexeystarchikov.moneywallet.Reports.Widget.ReportWidgetConfigureActivity;

public class WidgetHelper {
    public static void updateAllWidgets(Context context) {
        if (context == null)
            return;

        //AccountBalance widgets
        int[] ids = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(new ComponentName(context, AccountsBalanceWidget.class));
        if (ids.length > 0) {
            Intent intent = new Intent(context, AccountsBalanceWidget.class);
            intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
            context.sendBroadcast(intent);
        }

        //Report widgets
        ids = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(new ComponentName(context, ReportWidget.class));
        for (int id : ids) {
            ReportWidgetConfigureActivity.launchReportUpdater(context, id);
        }
    }

    public static void updateAccountsBalanceWidget(Context context, int widgetId) {
        if (context == null)
            return;

        Intent intent = new Intent(context, AccountsBalanceWidget.class);
        intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        context.sendBroadcast(intent);
    }
}
