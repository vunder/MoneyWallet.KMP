package ru.alexeystarchikov.moneywallet.Preferences;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.database.sqlite.SQLiteDatabase;
import android.util.AttributeSet;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.preference.DialogPreference;
import androidx.sqlite.db.SupportSQLiteDatabase;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.MainActivity;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.AppHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class DatabaseClearPreference extends DialogPreference {

    public DatabaseClearPreference(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    public DatabaseClearPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public DatabaseClearPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public DatabaseClearPreference(Context context) {
        super(context);
    }

    @Override
    public int getDialogLayoutResource() {
        return R.layout.dialog_pref_clear_database;
    }

//    @Override
//    public void onClick(DialogInterface dialog, int which) {
//        boolean canReset = mAllData.isChecked() ||
//                mAccounts.isChecked() || mAccountGroups.isChecked() ||
//                mTransactions.isChecked() || mTransactionImages.isChecked() ||
//                mTransactionReceivers.isChecked() || mTransactionCategories.isChecked() ||
//                mTransactionProjects.isChecked() || mScheduledTransactions.isChecked() ||
//                mBudgets.isChecked() || mCurrencies.isChecked();
//        if (!canReset) {
//            return;
//        }
//
//        if (which == DialogInterface.BUTTON_POSITIVE) {
//            mProgressBar.setVisibility(View.VISIBLE);
//            if (mAllData.isChecked()) {
//                mDatabase.close();
//                SQLiteDatabase.deleteDatabase(getContext().getDatabasePath("moneywallet.sqlite"));
//            } else {
//                SupportSQLiteDatabase db = mDatabase.getOpenHelper().getWritableDatabase();
//                db.beginTransaction();
//                if (mBudgets.isChecked()) {
//                    clearTable(db, "BudgetCategory");
//                    clearTable(db, "BudgetAccount");
//                    clearTable(db, "BudgetProject");
//                    clearTable(db, "BudgetReceiver");
//                    clearTable(db, "Budget");
//                }
//                if (mTransactionCategories.isChecked() || mTransactionProjects.isChecked() || mTransactionReceivers.isChecked()) {
//                    if (!mTransactions.isChecked()) {
//                        StringBuilder sb = new StringBuilder();
//                        if (mTransactionCategories.isChecked()) {
//                            sb.append("CategoryCategoryID=NULL");
//                        }
//                        if (mTransactionProjects.isChecked()) {
//                            if (sb.length() > 0) {
//                                sb.append(", ");
//                            }
//                            sb.append("ProjectProjectID=NULL");
//                        }
//                        if (sb.length() > 0) {
//                            db.execSQL(String.format("Update Split SET %s", sb.toString()));
//                        }
//                        if (mTransactionReceivers.isChecked()) {
//                            if (sb.length() > 0) {
//                                sb.append(", ");
//                            }
//                            sb.append("ReceiverReceiverID=NULL");
//                        }
//                        db.execSQL(String.format("Update \"Transaction\" SET %s", sb.toString()));
//                    }
//                    if (mScheduledTransactions.isChecked()) {
//                        StringBuilder sb = new StringBuilder();
//                        if (mTransactionCategories.isChecked()) {
//                            sb.append("CategoryCategoryID=NULL");
//                        }
//                        if (mTransactionProjects.isChecked()) {
//                            if (sb.length() > 0) {
//                                sb.append(", ");
//                            }
//                            sb.append("ProjectProjectID=NULL");
//                        }
//                        if (sb.length() > 0) {
//                            db.execSQL(String.format("Update ScheduledSplit SET %s", sb.toString()));
//                        }
//                        if (mTransactionReceivers.isChecked()) {
//                            if (sb.length() > 0) {
//                                sb.append(", ");
//                            }
//                            sb.append("ReceiverReceiverID=NULL");
//                        }
//                        db.execSQL(String.format("Update ScheduledTransaction SET %s", sb.toString()));
//                    }
//                }
//                if (mTransactionReceivers.isChecked()) {
//                    clearTable(db, "Receiver");
//                }
//                if (mTransactionCategories.isChecked()) {
//                    db.execSQL("UPDATE Category SET ParentCategoryCategoryID=NULL");
//                    clearTable(db, "Category");
//                }
//                if (mTransactionProjects.isChecked()) {
//                    db.execSQL("UPDATE Project SET ParentProjectProjectID=NULL");
//                    clearTable(db, "Project");
//                }
//                if (mTransactions.isChecked()) {
//                    clearTable(db, "TransactionImage");
//                    clearTable(db, "TransactionLocation");
//                    clearTable(db, "Split");
//                    db.execSQL("UPDATE \"Transaction\" SET OtherTransactionTransactionID=NULL");
//                    clearTable(db, "Transaction");
//                } else {
//                    if (mTransactionImages.isChecked()) {
//                        clearTable(db, "TransactionImage");
//                    }
//                }
//                if (mScheduledTransactions.isChecked()) {
//                    clearTable(db, "HistoryScheduledSplit");
//                    db.execSQL("UPDATE HistoryScheduledTransaction SET OtherTransactionHistoryScheduleID=NULL, ParentScheduledTransactionID=NULL");
//                    clearTable(db, "HistoryScheduledTransaction");
//
//                    clearTable(db, "ScheduledSplit");
//                    db.execSQL("UPDATE ScheduledTransaction SET OtherTransactionScheduleID=NULL");
//                    clearTable(db, "ScheduledTransaction");
//                }
//                if (mAccountGroups.isChecked()) {
//                    clearTable(db, "AccountGroupPair");
//                    clearTable(db, "AccountsGroup");
//                }
//                if (mAccounts.isChecked()) {
//                    clearTable(db, "Account");
//                }
//                if (mCurrencies.isChecked()) {
//                    clearTable(db, "CurrencyRate");
//                    clearTable(db, "Currency");
//                }
//                if (mTransactions.isChecked() && !mAccounts.isChecked()) {
//                    db.execSQL("UPDATE Account SET Balance=NULL;");
//                }
//                if (mTransactions.isChecked() || mBudgets.isChecked()) {
//                    db.execSQL("UPDATE Budget SET Balance=NULL,BalanceLastUpdate=NULL;");
//                }
//                db.endTransaction();
//                db.execSQL("VACUUM;");
//            }
//            getDialog().dismiss();
//
//            PreferencesHelper.readyToRestore(getContext());
//            AppHelper.triggerRebirth(getContext(), MainActivity.class);
//            Toast.makeText(getContext(),
//                    R.string.prefs_database_reset_complete,
//                    Toast.LENGTH_LONG
//            ).show();
//        } else {
//            super.onClick(dialog, which);
//        }
//    }

}
