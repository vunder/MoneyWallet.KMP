package ru.alexeystarchikov.moneywallet;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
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

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

/**
 * Implementation of App Widget functionality.
 * App Widget Configuration implemented in {@link AccountBalanceWidgetConfigureActivity AccountBalanceWidgetConfigureActivity}
 */
public class AccountBalanceWidget extends AppWidgetProvider {

    static void updateAppWidget(Context context, MoneyWalletDatabase db, AppWidgetManager appWidgetManager,
                                int appWidgetId) {

        int[] accountIds = AccountBalanceWidgetConfigureActivity.loadAccounts(context, appWidgetId);

        //Construct the RemoteViews object
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.account_balance_widget);

        //Setting background color
        int color = AccountBalanceWidgetConfigureActivity.loadBackgroundColor(context, appWidgetId);
        views.setInt(R.id.layout, "setBackgroundColor", color);

        Intent intent = new Intent(context, AccountBalanceWidgetConfigureActivity.class);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, appWidgetId, intent, 0);
        views.setOnClickPendingIntent(R.id.accounts_widget_configure, pendingIntent);

        boolean updated = true;

        if (accountIds.length > 0) {
            updated = update(views, R.id.account1, R.id.account1_image, R.id.account1_name, R.id.account1_balance, accountIds[0], db, context);
        }
        if (accountIds.length > 1) {
            updated = updated && update(views, R.id.account2, R.id.account2_image, R.id.account2_name, R.id.account2_balance, accountIds[1], db, context);
        } else {
            views.setViewVisibility(R.id.account2, View.GONE);
        }
        if (accountIds.length > 2) {
            updated = updated && update(views, R.id.account3, R.id.account3_image, R.id.account3_name, R.id.account3_balance, accountIds[2], db, context);
        } else {
            views.setViewVisibility(R.id.account3, View.GONE);
        }

        // Instruct the widget manager to update the widget
        if (updated) {
            appWidgetManager.updateAppWidget(appWidgetId, views);
        }
    }

    private static boolean update(RemoteViews views, int viewId, int imageId, int nameId, int balanceId, int accountId, MoneyWalletDatabase db, Context context) {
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

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        // There may be multiple widgets active, so update all of them
        MoneyWalletDatabase db = MoneyWalletDatabase.createInstance(context);
        for (int appWidgetId : appWidgetIds) {
            updateAppWidget(context, db, appWidgetManager, appWidgetId);
        }
        db.close();
    }

    @Override
    public void onDeleted(Context context, int[] appWidgetIds) {
        // When the user deletes the widget, delete the preference associated with it.
        for (int appWidgetId : appWidgetIds) {
            AccountBalanceWidgetConfigureActivity.deletePreferences(context, appWidgetId);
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
}

