package ru.alexeystarchikov.moneywallet.Preferences;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.DialogPreference;
import androidx.preference.PreferenceDialogFragmentCompat;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.MainActivity;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.AppHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class DatabaseResetPreferenceDialogFragmentCompat extends PreferenceDialogFragmentCompat {
    private static final String DELETE_ALL_DATA = "DeleteAllData";
    private static final String DELETE_ACCOUNTS = "DeleteAccounts";
    private static final String DELETE_GROUP_OF_ACCOUNTS = "DeleteGroupOfAccounts";
    private static final String DELETE_TRANSACTIONS = "DeleteTransactions";
    private static final String DELETE_RECEIVERS = "DeleteReceivers";
    private static final String DELETE_CATEGORIES = "DeleteCategories";
    private static final String DELETE_PROJECTS = "DeleteProjects";
    private static final String DELETE_SCHEDULED_TRANSACTION = "DeleteScheduledTransactions";
    private static final String DELETE_BUDGETS = "DeleteBudgets";
    private static final String DELETE_CURRENCIES = "DeleteCurrencies";
    private static final String DELETE_IMAGES = "DeleteImages";

    static DatabaseResetPreferenceDialogFragmentCompat newInstance(String key) {
        final DatabaseResetPreferenceDialogFragmentCompat fragment = new DatabaseResetPreferenceDialogFragmentCompat();
        final Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        fragment.setArguments(b);

        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) (getActivity()).getApplication()).getAppComponent().inject(this);
        }
    }

    @Inject
    MoneyWalletDatabase mDatabase;

    @BindView(R.id.progressBar)
    ProgressBar mProgressBar;
    @BindView(R.id.all_data)
    CheckBox mAllData;
    @BindView(R.id.accounts)
    CheckBox mAccounts;
    @BindView(R.id.account_groups)
    CheckBox mAccountGroups;
    @BindView(R.id.transactions)
    CheckBox mTransactions;
    @BindView(R.id.transaction_images)
    CheckBox mTransactionImages;
    @BindView(R.id.transaction_receivers)
    CheckBox mTransactionReceivers;
    @BindView(R.id.transaction_categories)
    CheckBox mTransactionCategories;
    @BindView(R.id.transaction_projects)
    CheckBox mTransactionProjects;
    @BindView(R.id.schedule)
    CheckBox mScheduledTransactions;
    @BindView(R.id.budgets)
    CheckBox mBudgets;
    @BindView(R.id.currencies)
    CheckBox mCurrencies;

    private Unbinder unbinder;

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        unbinder = ButterKnife.bind(this, view);

        DialogPreference preference = getPreference();
        if (preference instanceof DatabaseResetPreference) {
            DatabaseResetPreference dbResetPreference = (DatabaseResetPreference) preference;
            setCurrentState(dbResetPreference.getValue());
        }
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        if (positiveResult) {
            mProgressBar.setVisibility(View.VISIBLE);
            if (mAllData.isChecked()) {
                mDatabase.close();
                if (getContext() != null) {
                    SQLiteDatabase.deleteDatabase(getContext().getDatabasePath("moneywallet.sqlite"));
                }
            } else {
                SupportSQLiteDatabase db = mDatabase.getOpenHelper().getWritableDatabase();
                db.beginTransaction();
                if (mBudgets.isChecked()) {
                    clearTable(db, "BudgetCategory");
                    clearTable(db, "BudgetAccount");
                    clearTable(db, "BudgetProject");
                    clearTable(db, "BudgetReceiver");
                    clearTable(db, "Budget");
                }
                if (mTransactionCategories.isChecked() || mTransactionProjects.isChecked() || mTransactionReceivers.isChecked()) {
                    if (!mTransactions.isChecked()) {
                        StringBuilder sb = new StringBuilder();
                        if (mTransactionCategories.isChecked()) {
                            sb.append("CategoryCategoryID=NULL");
                        }
                        if (mTransactionProjects.isChecked()) {
                            if (sb.length() > 0) {
                                sb.append(", ");
                            }
                            sb.append("ProjectProjectID=NULL");
                        }
                        if (sb.length() > 0) {
                            db.execSQL(String.format("Update Split SET %s", sb.toString()));
                        }
                        if (mTransactionReceivers.isChecked()) {
                            if (sb.length() > 0) {
                                sb.append(", ");
                            }
                            sb.append("ReceiverReceiverID=NULL");
                        }
                        db.execSQL(String.format("Update `Transaction` SET %s", sb.toString()));
                    }
                    if (mScheduledTransactions.isChecked()) {
                        StringBuilder sb = new StringBuilder();
                        if (mTransactionCategories.isChecked()) {
                            sb.append("CategoryCategoryID=NULL");
                        }
                        if (mTransactionProjects.isChecked()) {
                            if (sb.length() > 0) {
                                sb.append(", ");
                            }
                            sb.append("ProjectProjectID=NULL");
                        }
                        if (sb.length() > 0) {
                            db.execSQL(String.format("Update ScheduledSplit SET %s", sb.toString()));
                        }
                        if (mTransactionReceivers.isChecked()) {
                            if (sb.length() > 0) {
                                sb.append(", ");
                            }
                            sb.append("ReceiverReceiverID=NULL");
                        }
                        db.execSQL(String.format("Update ScheduledTransaction SET %s", sb.toString()));
                    }
                }
                if (mTransactionReceivers.isChecked()) {
                    clearTable(db, "Receiver");
                }
                if (mTransactionCategories.isChecked()) {
                    db.execSQL("UPDATE Category SET ParentCategoryCategoryID=NULL");
                    clearTable(db, "Category");
                }
                if (mTransactionProjects.isChecked()) {
                    db.execSQL("UPDATE Project SET ParentProjectProjectID=NULL");
                    clearTable(db, "Project");
                }
                if (mTransactions.isChecked()) {
                    clearTable(db, "TransactionImage");
                    clearTable(db, "TransactionLocation");
                    clearTable(db, "Split");
                    db.execSQL("UPDATE `Transaction` SET OtherTransactionTransactionID=NULL");
                    clearTable(db, "Transaction");
                } else {
                    if (mTransactionImages.isChecked()) {
                        clearTable(db, "TransactionImage");
                    }
                }
                if (mScheduledTransactions.isChecked()) {
                    clearTable(db, "HistoryScheduledSplit");
                    db.execSQL("UPDATE HistoryScheduledTransaction SET OtherTransactionHistoryScheduleID=NULL, ParentScheduledTransactionID=NULL");
                    clearTable(db, "HistoryScheduledTransaction");

                    clearTable(db, "ScheduledSplit");
                    db.execSQL("UPDATE ScheduledTransaction SET OtherTransactionScheduleID=NULL");
                    clearTable(db, "ScheduledTransaction");
                }
                if (mAccountGroups.isChecked()) {
                    clearTable(db, "AccountGroupPair");
                    clearTable(db, "AccountsGroup");
                }
                if (mAccounts.isChecked()) {
                    clearTable(db, "Account");
                }
                if (mCurrencies.isChecked()) {
                    clearTable(db, "CurrencyRate");
                    clearTable(db, "Currency");
                }
                if (mTransactions.isChecked() && !mAccounts.isChecked()) {
                    db.execSQL("UPDATE Account SET Balance=NULL;");
                }
                if (mTransactions.isChecked() || mBudgets.isChecked()) {
                    db.execSQL("UPDATE Budget SET Balance=NULL,BalanceLastUpdate=NULL;");
                }
                db.endTransaction();
                db.execSQL("VACUUM;");
            }

            PreferencesHelper.readyToRestore(getContext());
            AppHelper.triggerRebirth(getContext(), MainActivity.class);
            Toast.makeText(getContext(),
                    R.string.prefs_database_reset_complete,
                    Toast.LENGTH_LONG
            ).show();
            DialogPreference preference = getPreference();
            if (preference instanceof DatabaseResetPreference) {
                DatabaseResetPreference dbResetPreference = (DatabaseResetPreference) preference;
                String value = getCurrentState();
                if (dbResetPreference.callChangeListener(value)) {
                    dbResetPreference.setValue(value);
                }
            }
        }
    }

    private void clearTable(SupportSQLiteDatabase db, String tableName) {
        db.execSQL(String.format("DELETE FROM `%s`", tableName));
        try (Cursor cursor = db.query("SELECT * FROM sqlite_sequence WHERE name=?", new Object[]{tableName})) {
            if (cursor.moveToNext())
                db.execSQL("UPDATE sqlite_sequence SET seq=0 WHERE name=?", new Object[]{tableName});
            else
                db.execSQL("INSERT INTO sqlite_sequence (name, seq) VALUES (?, 0)", new Object[]{tableName});
        }
    }

    @OnCheckedChanged({R.id.all_data, R.id.accounts, R.id.account_groups, R.id.transactions, R.id.transaction_images, R.id.transaction_receivers, R.id.transaction_categories, R.id.transaction_projects, R.id.schedule, R.id.budgets, R.id.currencies})
    void allDataChanged() {
        updateState();
    }

    @OnCheckedChanged(R.id.accounts)
    void accountsChanged(boolean flag) {
        if (flag) {
            mAccountGroups.setChecked(true);
            mTransactions.setChecked(true);
            mScheduledTransactions.setChecked(true);
        }
    }

    @OnCheckedChanged(R.id.transactions)
    void transactionsChanged() {
        mTransactionImages.setChecked(true);
    }

    @OnCheckedChanged(R.id.transaction_categories)
    void transactionCategoriesChanged(boolean flag) {
        if (flag) {
            mBudgets.setChecked(true);
        }
    }

    @OnCheckedChanged(R.id.currencies)
    void currenciesChanged(boolean flag) {
        if (flag) {
            mAccounts.setChecked(true);
        }
    }

    private void updateState() {
        mAccounts.setEnabled(!mAllData.isChecked() && !mCurrencies.isChecked());
        boolean accountDependencies = !mAllData.isChecked() && !mAccounts.isChecked();
        mAccountGroups.setEnabled(accountDependencies);
        mTransactions.setEnabled(accountDependencies);
        mTransactionImages.setEnabled(!mTransactions.isChecked());
        mTransactionReceivers.setEnabled(!mAllData.isChecked());
        mTransactionCategories.setEnabled(!mAllData.isChecked());
        mTransactionProjects.setEnabled(!mAllData.isChecked());
        mScheduledTransactions.setEnabled(accountDependencies);
        boolean budgetDependencies = !mAllData.isChecked() && !mTransactionCategories.isChecked() && !mTransactionProjects.isChecked() && !mTransactionReceivers.isChecked() && !mAccounts.isChecked();
        mBudgets.setEnabled(budgetDependencies);
        mCurrencies.setEnabled(!mAllData.isChecked());

        AlertDialog d = (AlertDialog) getDialog();
        if (d != null) {
            Button button = d.getButton(AlertDialog.BUTTON_POSITIVE);
            if (button != null) {
                boolean enabled = mAccounts.isEnabled() || mAccountGroups.isEnabled() || mTransactions.isEnabled()
                        || mTransactionImages.isEnabled() || mTransactionReceivers.isEnabled() || mTransactionCategories.isEnabled()
                        || mTransactionProjects.isEnabled() || mScheduledTransactions.isEnabled() || mBudgets.isEnabled()
                        || mCurrencies.isEnabled();
                button.setEnabled(enabled);
            }
        }
    }

    private String getCurrentState() {
        Set<String> checked = new HashSet<>();
        if (mAllData.isChecked())
            checked.add(DELETE_ALL_DATA);
        if (mAccounts.isChecked())
            checked.add(DELETE_ACCOUNTS);
        if (mAccountGroups.isChecked())
            checked.add(DELETE_GROUP_OF_ACCOUNTS);
        if (mTransactions.isChecked())
            checked.add(DELETE_TRANSACTIONS);
        if (mTransactionImages.isChecked())
            checked.add(DELETE_IMAGES);
        if (mTransactionReceivers.isChecked())
            checked.add(DELETE_RECEIVERS);
        if (mTransactionCategories.isChecked())
            checked.add(DELETE_CATEGORIES);
        if (mTransactionProjects.isChecked())
            checked.add(DELETE_PROJECTS);
        if (mScheduledTransactions.isChecked())
            checked.add(DELETE_SCHEDULED_TRANSACTION);
        if (mBudgets.isChecked())
            checked.add(DELETE_BUDGETS);
        if (mCurrencies.isChecked())
            checked.add(DELETE_CURRENCIES);

        return TextUtils.join(",", checked);
    }

    private void setCurrentState(String value) {
        Set<String> checked = value != null
                ? new HashSet<>(Arrays.asList(value.split(",")))
                : new HashSet<>();
        mAllData.setChecked(checked.isEmpty() || checked.contains(DELETE_ALL_DATA));
        mAccounts.setChecked(checked.isEmpty() || checked.contains(DELETE_ACCOUNTS));
        mAccountGroups.setChecked(checked.isEmpty() || checked.contains(DELETE_GROUP_OF_ACCOUNTS));
        mTransactions.setChecked(checked.isEmpty() || checked.contains(DELETE_TRANSACTIONS));
        mTransactionImages.setChecked(checked.isEmpty() || checked.contains(DELETE_IMAGES));
        mTransactionReceivers.setChecked(checked.isEmpty() || checked.contains(DELETE_RECEIVERS));
        mTransactionCategories.setChecked(checked.isEmpty() || checked.contains(DELETE_CATEGORIES));
        mTransactionProjects.setChecked(checked.isEmpty() || checked.contains(DELETE_PROJECTS));
        mScheduledTransactions.setChecked(checked.isEmpty() || checked.contains(DELETE_SCHEDULED_TRANSACTION));
        mBudgets.setChecked(checked.isEmpty() || checked.contains(DELETE_BUDGETS));
        mCurrencies.setChecked(checked.isEmpty() || checked.contains(DELETE_CURRENCIES));
    }
}
