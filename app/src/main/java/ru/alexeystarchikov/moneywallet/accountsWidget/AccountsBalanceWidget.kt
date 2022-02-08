package ru.alexeystarchikov.moneywallet.accountsWidget

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import ru.alexeystarchikov.moneywallet.accounts.AccountDetailsActivity
import ru.alexeystarchikov.moneywallet.R

class AccountsBalanceWidget : AppWidgetProvider() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (intent!!.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE) {
            val appWidgetIds =
                appWidgetManager.getAppWidgetIds(ComponentName(context!!, this.javaClass))
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.accounts_list)
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
        super.onReceive(context, intent)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // There may be multiple widgets active, so update all of them
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onDeleted(context: Context?, appWidgetIds: IntArray?) {
        // When the user deletes the widget, delete the preference associated with it.
        for (appWidgetId in appWidgetIds!!) {
            AccountsBalanceWidgetConfigureActivity.deletePreferences(context!!, appWidgetId)
        }
    }

    override fun onEnabled(context: Context?) {
        // Enter relevant functionality for when the first widget is created
    }

    override fun onDisabled(context: Context?) {
        AccountsBalanceWidgetConfigureActivity.removePreferences(context!!)
    }

    @SuppressLint("UnspecifiedImmutableFlag")
    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        // Set up the intent that starts the ListViewService, which will
        // provide the views for this collection.
        val intent = Intent(context, AccountsWidgetService::class.java).apply {
            // Add the app widget ID to the intent extras.
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            data = Uri.parse(this.toUri(Intent.URI_INTENT_SCHEME))
        }
        // Instantiate the RemoteViews object for the app widget layout.
        val rv = RemoteViews(context.packageName, R.layout.accounts_balance_widget).apply {
            // Set up the RemoteViews object to use a RemoteViews adapter.
            // This adapter connects to a RemoteViewsService through the
            // specified intent.
            // This is how you populate the data.
            setRemoteAdapter(R.id.accounts_list, intent)

            // The empty view is displayed when the collection has no items.
            // It should be in the same layout used to instantiate the
            // RemoteViews object.
            setEmptyView(R.id.accounts_list, R.id.empty_view)
        }

        // Trigger listview item click
        val startActivityIntent = Intent(context, AccountDetailsActivity::class.java)
        val startActivityPendingIntent = PendingIntent.getActivity(
            context,
            0,
            startActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
        )
        rv.setPendingIntentTemplate(R.id.accounts_list, startActivityPendingIntent)

        //
        // Do additional processing specific to this app widget...
        //
        // Configure button click
        val configureIntent = Intent(context, AccountsBalanceWidgetConfigureActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            data = Uri.parse(this.toUri(Intent.URI_INTENT_SCHEME))
        }
        val configurePendingIntent = PendingIntent.getActivity(
            context,
            appWidgetId,
            configureIntent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        )
        rv.setOnClickPendingIntent(R.id.accounts_widget_configure, configurePendingIntent)

        //Setting background color
        val color = AccountsBalanceWidgetConfigureActivity.loadBackgroundColor(context, appWidgetId)
        rv.setInt(R.id.layout, "setBackgroundColor", color)

        appWidgetManager.updateAppWidget(appWidgetId, rv)
    }
}
