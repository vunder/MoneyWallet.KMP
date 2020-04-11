package ru.alexeystarchikov.moneywallet.helpers;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import ru.alexeystarchikov.moneywallet.AccountsWidget.AccountsBalanceWidget;

public class WidgetHelper {
    public static void updateAccountsBalanceWidgets(Context context) {
        if (context == null)
            return;

        int[] ids = AppWidgetManager.getInstance(context)
                .getAppWidgetIds(new ComponentName(context, AccountsBalanceWidget.class));
        if (ids.length > 0) {
            Intent intent = new Intent(context, AccountsBalanceWidget.class);
            intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
            intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
            context.sendBroadcast(intent);
        }
    }

    public static void updateAccountsBalanceWidget(Context context, int widgetId) {
        if (context == null)
            return;

        Intent intent = new Intent(context, AccountsBalanceWidget.class);
        intent.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, new int[]{widgetId});
        context.sendBroadcast(intent);
    }
}
