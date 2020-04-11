package ru.alexeystarchikov.moneywallet.AccountsWidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import androidx.preference.PreferenceManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ru.alexeystarchikov.moneywallet.AccountDetailsActivity;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class AccountsWidgetServiceFactory implements RemoteViewsService.RemoteViewsFactory {
    private Context context;
    private List<Account> accounts = new ArrayList<>();
    private Map<Integer, Currency> currencies = new HashMap<>();
    private int appWidgetId;

    public AccountsWidgetServiceFactory(Context context, Intent intent) {
        this.context = context;
        appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID);
    }

    @Override
    public void onCreate() {
        // In onCreate() you set up any connections / cursors to your data source. Heavy lifting,
        // for example downloading or creating content etc, should be deferred to onDataSetChanged()
        // or getViewAt(). Taking more than 20 seconds in this call will result in an ANR.
        refreshList();
    }

    @Override
    public void onDataSetChanged() {
        // Fetching JSON data from server and add them to records arraylist
        refreshList();
    }

    @Override
    public void onDestroy() {
        accounts.clear();
        currencies.clear();
    }

    @Override
    public int getCount() {
        return accounts.size();
    }

    // Given the position (index) of a WidgetItem in the array, use the item's text value in
    // combination with the app widget item XML file to construct a RemoteViews object.
    @Override
    public RemoteViews getViewAt(int position) {
        // position will always range from 0 to getCount() - 1.
        // Construct a RemoteViews item based on the app widget item XML file, and set the
        // text based on the position.
        RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.accounts_balance_widget_item);
        // feed row
        updateItem(rv, position);
        // end feed row

        // Next, set a fill-intent, which will be used to fill in the pending intent template
        // that is set on the collection view in ListViewWidgetProvider.
        Bundle extras = new Bundle();
        extras.putInt(AccountsBalanceWidget.EXTRA_ITEM, position);
        Intent fillInIntent = new Intent();
        fillInIntent.putExtra("homescreen_meeting", accounts.get(position).getId());
        fillInIntent.putExtras(extras);

        // Make it possible to distinguish the individual on-click
        // action of a given item
        rv.setOnClickFillInIntent(R.id.account_image, fillInIntent);

        // Return the RemoteViews object.
        return rv;
    }

    @Override
    public RemoteViews getLoadingView() {
        return null;
    }

    @Override
    public int getViewTypeCount() {
        return 1;
    }

    @Override
    public long getItemId(int position) {
        return accounts.get(position).getId();
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    private void updateItem(RemoteViews remoteViews, int position) {
        Account account = accounts.get(position);
        if (account != null) {
            Currency currency = currencies.get(account.getCurrencyId());
            byte[] bytes = account.getImage();
            if (bytes != null) {
                Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                remoteViews.setImageViewBitmap(R.id.account_image, bmp);
            } else {
                switch (account.getType()) {
                    case BankAccount:
                        remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_bankaccount);
                        break;
                    case Cash:
                        remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_cash);
                        break;
                    case Credit:
                        remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_bankloan);
                        break;
                    case CreditCard:
                    case DebitCard:
                        remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_card);
                        break;
                    case Investments:
                        remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_investments);
                        break;
                    case Loan:
                        remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_loan);
                        break;
                    case Other:
                        remoteViews.setImageViewResource(R.id.account_image, R.drawable.account_type_other);
                        break;
                    default:
                        remoteViews.setImageViewResource(R.id.account_image, android.R.color.transparent);
                        break;
                }
            }
            remoteViews.setTextViewText(R.id.account_name, account.getName());
            if (currency != null) {
                boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                currency.setPreserveDecimals(preserveDecimals);
            }
            BigDecimal balance = account.getBalance();
            if (balance == null) {
                balance = BigDecimal.ZERO;
            }
            remoteViews.setTextViewText(
                    R.id.account_balance,
                    currency != null
                            ? currency.amountToText(balance)
                            : balance.toString()
            );
            //Open account details on click
            Intent intent = new Intent(context, AccountDetailsActivity.class);
            Bundle bundle = new Bundle();
            bundle.putInt(AccountDetailsActivity.EXTRA_ACCOUNT_ID, account.getId());
            intent.putExtras(bundle);
            intent.setData(Uri.parse(intent.toUri(Intent.URI_INTENT_SCHEME)));
            PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent, 0);
            // Get the layout for the App Widget and attach an on-click listener to the button
            remoteViews.setOnClickPendingIntent(R.id.widget_item_layout, pendingIntent);
        }
    }

    private void refreshList() {
        accounts.clear();
        currencies.clear();
        MoneyWalletDatabase db = MoneyWalletDatabase.createInstance(context);
        int[] accountIds = AccountsBalanceWidgetConfigureActivity.loadAccounts(context, appWidgetId);
        for (int id : accountIds) {
            accounts.add(db.getAccountDao().get(id));
        }
        for (Account account : accounts) {
            currencies.put(account.getCurrencyId(), db.getCurrencyDao().get(account.getCurrencyId()));
        }
        db.close();
    }
}
