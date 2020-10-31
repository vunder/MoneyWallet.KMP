package ru.alexeystarchikov.moneywallet.AccountsWidget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import com.jaredrummler.android.colorpicker.ColorPickerDialog;
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.PreferenceManager;

import butterknife.BindView;
import butterknife.ButterKnife;
import ru.alexeystarchikov.moneywallet.dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.helpers.ImageUtilsKt;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

public class AccountsBalanceWidgetConfigureActivity extends AppCompatActivity
        implements ColorPickerDialogListener {

    public static class Item {
        private Account Account;
        boolean Checked;
        String Name;
        String Balance;

        Item(Account account, String balance, boolean checked) {
            Account = account;
            Name = account.getName();
            Balance = balance;
            Checked = checked;
        }

        boolean isChecked() {
            return Checked;
        }
    }

    static class ViewHolder {
        CheckBox checkBox;
        ImageView icon;
        TextView text;
        TextView status;
        TextView balance;
    }

    public static class ItemsListAdapter extends BaseAdapter {

        private Context context;
        private List<Item> list;
        private int selectedCount = 0;

        ItemsListAdapter(Context c, List<Item> l) {
            context = c;
            list = l;
            for (Item item : list) {
                if (item.Checked) {
                    ++selectedCount;
                }
            }
        }

        @Override
        public int getCount() {
            return list.size();
        }

        @Override
        public Object getItem(int position) {
            return list.get(position);
        }

        public Item get(int position) {
            return list.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        boolean isChecked(int position) {
            return list.get(position).Checked;
        }

        @Override
        public View getView(final int position, View convertView, ViewGroup parent) {
            View rowView = convertView;

            // reuse views
            ViewHolder viewHolder = new ViewHolder();
            if (rowView == null) {
                LayoutInflater inflater = ((Activity) context).getLayoutInflater();
                rowView = inflater.inflate(R.layout.list_item_widget_account, parent, false);

                viewHolder.checkBox = rowView.findViewById(R.id.account_checkbox);
                viewHolder.icon = rowView.findViewById(R.id.account_image);
                viewHolder.text = rowView.findViewById(R.id.account_name);
                viewHolder.status = rowView.findViewById(R.id.account_closed);
                viewHolder.balance = rowView.findViewById(R.id.account_balance);
                rowView.setTag(viewHolder);
            } else {
                viewHolder = (ViewHolder) rowView.getTag();
            }

            rowView.setOnClickListener(v -> {
                boolean newState = !isChecked(position);
                list.get(position).Checked = newState;
                selectedCount = newState
                        ? selectedCount + 1
                        : selectedCount - 1;
                ItemsListAdapter.this.notifyDataSetChanged();
//                if ((newState && selectedCount < 3) || (!newState && selectedCount > 1)) {
//                    list.get(position).Checked = newState;
//                    selectedCount = newState
//                            ? selectedCount + 1
//                            : selectedCount - 1;
//                    ItemsListAdapter.this.notifyDataSetChanged();
//                } else {
//                    Toast.makeText(
//                            context,
//                            newState
//                                    ? R.string.widget_accounts_not_more_than_tree
//                                    : R.string.widget_accounts_not_less_than_one,
//                            Toast.LENGTH_LONG)
//                            .show();
//                }
            });

            Account account = list.get(position).Account;
            if (account.getImage() != null) {
//                Bitmap bmp = BitmapFactory.decodeByteArray(list.get(position).Account.getImage(), 0, account.getImage().length);
                Bitmap bmp = ImageUtilsKt.decodeSampledBitmapFromResource(account.getImage(), 100, 100);
                viewHolder.icon.setImageBitmap(bmp);
            } else {
                switch (list.get(position).Account.getType()) {
                    case BankAccount:
                        viewHolder.icon.setImageResource(R.drawable.account_type_bankaccount);
                        break;
                    case Cash:
                        viewHolder.icon.setImageResource(R.drawable.account_type_cash);
                        break;
                    case Credit:
                        viewHolder.icon.setImageResource(R.drawable.account_type_bankloan);
                        break;
                    case CreditCard:
                    case DebitCard:
                        viewHolder.icon.setImageResource(R.drawable.account_type_card);
                        break;
                    case Investments:
                        viewHolder.icon.setImageResource(R.drawable.account_type_investments);
                        break;
                    case Loan:
                        viewHolder.icon.setImageResource(R.drawable.account_type_loan);
                        break;
                    case Other:
                        viewHolder.icon.setImageResource(R.drawable.account_type_other);
                        break;
                    default:
                        viewHolder.icon.setImageResource(android.R.color.transparent);
                        break;
                }
            }
            viewHolder.checkBox.setChecked(list.get(position).isChecked());

            final String itemStr = list.get(position).Name;
            viewHolder.text.setText(itemStr);
            viewHolder.status.setVisibility(list.get(position).Account.isOpen() ? View.GONE : View.VISIBLE);
            final String itemStr1 = list.get(position).Balance;
            viewHolder.balance.setText(itemStr1);


            viewHolder.checkBox.setTag(position);

            viewHolder.checkBox.setOnClickListener(view -> {
                boolean newState = !isChecked(position);
                list.get(position).Checked = newState;
                selectedCount = newState
                        ? selectedCount + 1
                        : selectedCount - 1;
//                if ((newState && selectedCount < 3) || (!newState && selectedCount > 1)) {
//                    list.get(position).Checked = newState;
//                    selectedCount = newState
//                            ? selectedCount + 1
//                            : selectedCount - 1;
//                } else {
//                    ((CheckBox) view).setChecked(isChecked(position));
//                    Toast.makeText(
//                            context,
//                            newState
//                                    ? R.string.widget_accounts_not_more_than_tree
//                                    : R.string.widget_accounts_not_less_than_one,
//                            Toast.LENGTH_LONG)
//                            .show();
//                }
            });

            viewHolder.checkBox.setChecked(isChecked(position));

            return rowView;
        }
    }

    private static final String PREFS_NAME = AccountsBalanceWidget.class.getCanonicalName();
    private static final String PREF_PREFIX_KEY = "accounts_";
    private static final String COLOR_KEY = "_color";
    private int mAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private List<Account> mAccounts;

    static int[] loadAccounts(Context context, int appWidgetId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String value = prefs.getString(PREF_PREFIX_KEY + appWidgetId, "");
        if (!StringUtils.isEmpty(value)) {
            String[] values = value.split(",");
            int[] ids = new int[values.length];
            for (int i = 0; i < values.length; ++i) {
                ids[i] = Integer.parseInt(values[i]);
            }
            return ids;
        }
        return new int[]{};
    }

    static int loadBackgroundColor(Context context, int appWidgetId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(PREF_PREFIX_KEY + appWidgetId + COLOR_KEY, Color.WHITE);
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

    static void saveBackgroundColor(Context context, int appWidgetId, int color) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(PREF_PREFIX_KEY + appWidgetId + COLOR_KEY, color)
                .apply();
    }

    static void deletePreferences(Context context, int appWidgetId) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(PREF_PREFIX_KEY + appWidgetId)
                .remove(PREF_PREFIX_KEY + appWidgetId + COLOR_KEY)
                .apply();
    }

    static void removePreferences(Context context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply();
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @BindView(R.id.appwidget_list)
    ListView mListView;
    private ItemsListAdapter myItemsListAdapter;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ((App) getApplication()).getAppComponent().inject(this);

        AppThemeHelper.changeTheme(this);
        AppLanguageHelper.changeLanguage(this);

        // Set the result to CANCELED.  This will cause the widget host to cancel
        // out of the widget placement if the user presses the back button.
        setResult(RESULT_CANCELED);

        setContentView(R.layout.accounts_balance_widget_configure);
        setTitle(R.string.widget_accounts_title);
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
            PreferencesHelper.reorderAccountList(list, this);
            mAccounts = list;
            List<Item> items = new ArrayList<>();
            int[] ids = loadAccounts(this, mAppWidgetId);
            Arrays.sort(ids);
            int count = 0;
            for (Account account : mAccounts) {
                BigDecimal balance = account.getBalance();
                if (balance == null) {
                    balance = mDatabase.getAccountDao().getBalance(account.getId());
                }
                Currency currency = mDatabase.getCurrencyDao().get(account.getCurrencyId());
                boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(AccountsBalanceWidgetConfigureActivity.this).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                currency.setPreserveDecimals(preserveDecimals);
                int index = Arrays.binarySearch(ids, account.getId());
                items.add(new Item(account, currency.amountToText(balance), index >= 0 || (ids.length <= 0 && count++ < 3)));
            }
            myItemsListAdapter = new ItemsListAdapter(this, items);
            mListView.setAdapter(myItemsListAdapter);
        });
        int color = loadBackgroundColor(this, mAppWidgetId);
        findViewById(R.id.appwidget_list).setBackgroundColor(color);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_account_balance_widget, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.save) {
            final Context context = AccountsBalanceWidgetConfigureActivity.this;

            List<Integer> ids = new ArrayList<>();
            for (int i = 0; i < myItemsListAdapter.getCount(); ++i) {
                if (myItemsListAdapter.get(i).Checked) {
                    ids.add(myItemsListAdapter.get(i).Account.getId());
                }
            }
            saveAccounts(this, mAppWidgetId, ids);

            // It is the responsibility of the configuration activity to update the app widget
//            AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
//            AccountsBalanceWidget.updateAppWidget(context, mDatabase, appWidgetManager, mAppWidgetId);
            WidgetHelper.updateAccountsBalanceWidget(context, mAppWidgetId);

            // Make sure we pass back the original appWidgetId
            Intent resultValue = new Intent();
            resultValue.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, mAppWidgetId);
            setResult(RESULT_OK, resultValue);
            finish();
            return true;
        } else if (item.getItemId() == R.id.color) {
            int color = loadBackgroundColor(this, mAppWidgetId);
            ColorPickerDialog.newBuilder()
                    .setShowAlphaSlider(true)
                    .setColor(color)
                    .show(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onColorSelected(int dialogId, int color) {
        findViewById(R.id.appwidget_list).setBackgroundColor(color);
        saveBackgroundColor(this, mAppWidgetId, color);
    }

    @Override
    public void onDialogDismissed(int dialogId) {

    }
}
