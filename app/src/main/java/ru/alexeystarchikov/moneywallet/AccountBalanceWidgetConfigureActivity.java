package ru.alexeystarchikov.moneywallet;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import androidx.appcompat.app.AppCompatActivity;
import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import io.apptik.widget.multiselectspinner.MultiSelectSpinner;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;

/**
 * The configuration screen for the {@link AccountBalanceWidget AccountBalanceWidget} AppWidget.
 */
public class AccountBalanceWidgetConfigureActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "ru.alexeystarchikov.moneywallet.AccountBalanceWidget";
    private static final String PREF_PREFIX_KEY = "accounts_";
    private int mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private List<Account> mAccounts;

    @OnClick(R.id.add_button)
    void addWidget() {
        final Context context = AccountBalanceWidgetConfigureActivity.this;

        boolean[] selected = mSpinner.getSelected();
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < selected.length; ++i) {
            if (selected[i]) {
                ids.add(mAccounts.get(i).getId());
            }
        }
        saveAccounts(this, mAppWidgetId, ids);

        // It is the responsibility of the configuration activity to update the app widget
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        AccountBalanceWidget.updateAppWidget(context, appWidgetManager, mAppWidgetId);

        // Make sure we pass back the original appWidgetId
        Intent resultValue = new Intent();
        resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
        setResult(RESULT_OK, resultValue);
        finish();
    }

//    public AccountBalanceWidgetConfigureActivity() {
//        super();
//    }

    static int[] loadAccounts(Context context, int appWidgetId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String value = prefs.getString(PREF_PREFIX_KEY + appWidgetId, "");
        if (!Utils.isEmpty(value)) {
            String[] values = value.split(",");
            int[] ids = new int[values.length];
            for (int i = 0; i < values.length; ++i) {
                ids[i] = Integer.parseInt(values[i]);
            }
            return ids;
        }
        return new int[]{};
    }

    static void saveAccounts(Context context, int appWidgetId, List<Integer> ids) {
        String[] values = new String[ids.size()];
        for (int i = 0; i < ids.size(); ++i) {
            values[i] = Integer.toString(ids.get(i));
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(PREF_PREFIX_KEY + appWidgetId, TextUtils.join(",", values))
                .apply();
    }

    static void deletePreferences(Context context, int appWidgetId) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(PREF_PREFIX_KEY + appWidgetId)
                .apply();
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @BindView(R.id.accounts)
    MultiSelectSpinner mSpinner;

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);

        ((App) getApplication()).getAppComponent().inject(this);

        // Set the result to CANCELED.  This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED);

        setContentView(R.layout.account_balance_widget_configure);
        ButterKnife.bind(this);

        // Find the widget id from the intent.
        Intent intent = getIntent();
        Bundle extras = intent.getExtras();
        if (extras != null) {
            mAppWidgetId = extras.getInt(
                    AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        }

        // If this activity was started with an intent without an app widget ID, finish with an error.
        if (mAppWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish();
            return;
        }

        updateView();
    }

    private void updateView() {
        mDatabase.getAccountDao().getAll().observe(this, list -> {
            mAccounts = list;
            ArrayAdapter<String> accountsAdapter = new ArrayAdapter<>(
                    this,
                    android.R.layout.simple_list_item_multiple_choice
            );
            for (Account account : mAccounts) {
                accountsAdapter.add(account.getName());
            }
            mSpinner.setListAdapter(accountsAdapter)
                    .setMaxSelectedItems(3)
                    .setMinSelectedItems(1);

            int[] ids = loadAccounts(this, mAppWidgetId);
            if (ids.length > 0) {
                for (int id : loadAccounts(this, mAppWidgetId)) {
                    for (int j = 0; j < mAccounts.size(); ++j) {
                        if (list.get(j).getId() == id) {
                            mSpinner.selectItem(j, true);
                            break;
                        }
                    }
                }
            } else {
                mSpinner.selectItem(0, true)
                        .selectItem(1, true)
                        .selectItem(2, true);
            }
        });

    }
}

