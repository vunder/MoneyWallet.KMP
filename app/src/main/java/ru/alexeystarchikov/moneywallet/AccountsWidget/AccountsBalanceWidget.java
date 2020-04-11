package ru.alexeystarchikov.moneywallet.AccountsWidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

import androidx.preference.PreferenceManager;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.AccountDetailsActivity;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.MainActivity;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Preferences.SettingsActivity;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

/**
 * Implementation of App Widget functionality.
 * App Widget Configuration implemented in {@link AccountsBalanceWidgetConfigureActivity AccountBalanceWidgetConfigureActivity}
 */
public class AccountsBalanceWidget extends AppWidgetProvider {
    public static final String EXTRA_ITEM = "com.example.edockh.EXTRA_ITEM";

    @Override
    public void onReceive(Context context, Intent intent) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        if (!StringUtils.textChanged(intent.getAction(), AppWidgetManager.ACTION_APPWIDGET_UPDATE)) {
            int[] appWidgetIds = mgr.getAppWidgetIds(new ComponentName(context, this.getClass()));
            mgr.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.list_view);
        }
        super.onReceive(context, intent);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        // There may be multiple widgets active, so update all of them
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId);
        }
        super.onUpdate(context, appWidgetManager, appWidgetIds);
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        // When the user deletes the widget, delete the preference associated with it.
        for (int appWidgetId : appWidgetIds) {
            AccountsBalanceWidgetConfigureActivity.deletePreferences(context, appWidgetId);
        }
    }

    @Override
    public void onEnabled(Context context) {
        // Enter relevant functionality for when the first widget is created
    }

    @Override
    public void onDisabled(Context context) {
        // Enter relevant functionality for when the last widget is disabled
    }

    private void updateAppWidget(Context context, AppWidgetManager appWidgetManager, int appWidgetId) {
        // Set up the intent that starts the ListViewService, which will
        // provide the views for this collection.
        Intent intent = new Intent(context, AccountsWidgetService.class);
        // Add the app widget ID to the intent extras.
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        intent.setData(Uri.parse(intent.toUri(Intent.URI_INTENT_SCHEME)));
        // Instantiate the RemoteViews object for the app widget layout.
        RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.accounts_balance_widget);
        // Set up the RemoteViews object to use a RemoteViews adapter.
        // This adapter connects
        // to a RemoteViewsService  through the specified intent.
        // This is how you populate the data.
        rv.setRemoteAdapter(R.id.accounts_list, intent);
        // Trigger listview item click
        Intent startActivityIntent = new Intent(context, SettingsActivity.class);
        PendingIntent startActivityPendingIntent = PendingIntent.getActivity(context, 0, startActivityIntent, PendingIntent.FLAG_UPDATE_CURRENT);
        rv.setPendingIntentTemplate(R.id.accounts_list, startActivityPendingIntent);
        // The empty view is displayed when the collection has no items.
        // It should be in the same layout used to instantiate the RemoteViews  object above.
        rv.setEmptyView(R.id.accounts_list, R.id.empty_view);

        //
        // Do additional processing specific to this app widget...
        //
        // Configure button click
        Intent configureIntent = new Intent(context, AccountsBalanceWidgetConfigureActivity.class);
        configureIntent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        configureIntent.setData(Uri.parse(intent.toUri(Intent.URI_INTENT_SCHEME)));
        PendingIntent pendingIntent = PendingIntent.getActivity(context, appWidgetId, configureIntent, 0);
        rv.setOnClickPendingIntent(R.id.accounts_widget_configure, pendingIntent);

        //Setting background color
        int color = AccountsBalanceWidgetConfigureActivity.loadBackgroundColor(context, appWidgetId);
        rv.setInt(R.id.layout, "setBackgroundColor", color);

        appWidgetManager.updateAppWidget(appWidgetId, rv);
    }

    private boolean update(RemoteViews views, int viewId, int imageId, int nameId, int balanceId, int accountId, MoneyWalletDatabase db, Context context) {
        Account account = db.getAccountDao().get(accountId);
        if (account != null) {
            byte[] bytes = account.getImage();
            if (bytes != null) {
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                views.setImageViewBitmap(imageId, bmp);
            } else {
                switch (account.getType()) {
                    case BankAccount:
                        views.setImageViewResource(imageId, R.drawable.account_type_bankaccount);
                        break;
                    case Cash:
                        views.setImageViewResource(imageId, R.drawable.account_type_cash);
                        break;
                    case Credit:
                        views.setImageViewResource(imageId, R.drawable.account_type_bankloan);
                        break;
                    case CreditCard:
                    case DebitCard:
                        views.setImageViewResource(imageId, R.drawable.account_type_card);
                        break;
                    case Investments:
                        views.setImageViewResource(imageId, R.drawable.account_type_investments);
                        break;
                    case Loan:
                        views.setImageViewResource(imageId, R.drawable.account_type_loan);
                        break;
                    case Other:
                        views.setImageViewResource(imageId, R.drawable.account_type_other);
                        break;
                    default:
                        views.setImageViewResource(imageId, android.R.color.transparent);
                        break;
                }
            }
            views.setTextViewText(nameId, account.getName());
            Currency currency = db.getCurrencyDao().get(account.getCurrencyId());
            boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
            currency.setPreserveDecimals(preserveDecimals);
            BigDecimal balance = account.getBalance();
            if (balance == null) {
                balance = BigDecimal.valueOf(db.getAccountDao().getBalance(account.getId()));
            }
            views.setTextViewText(balanceId, currency.amountToText(balance));
            //Open account details on click
            Intent intent = new Intent(context, AccountDetailsActivity.class);
            Bundle bundle = new Bundle();
            bundle.putInt(AccountDetailsActivity.EXTRA_ACCOUNT_ID, accountId);
            intent.putExtras(bundle);
            intent.setData(Uri.parse(intent.toUri(Intent.URI_INTENT_SCHEME)));
            PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent, 0);
            // Get the layout for the App Widget and attach an on-click listener to the button
            views.setOnClickPendingIntent(viewId, pendingIntent);
            return true;
        }
        return false;
    }
}

