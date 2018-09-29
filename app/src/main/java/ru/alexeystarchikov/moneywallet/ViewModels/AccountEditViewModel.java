package ru.alexeystarchikov.moneywallet.ViewModels;

import android.app.Activity;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import javax.inject.Inject;

import androidx.lifecycle.ViewModel;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class AccountEditViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;
    private Account mAccount;
    private boolean mConsider;

    @Inject
    public AccountEditViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    public void setAccount(Account model) {
        mAccount = model;
        mConsider = mAccount == null || mAccount.isConsiderBalance();
    }

    public void setConsider(boolean value) {

    }

    public void save(Activity activity) {
        if (mAccount != null) {
            if (mAccount.isConsiderBalance()) {
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity.getApplicationContext());
                SharedPreferences.Editor editor = preferences.edit();
                PreferencesHelper.resetReview(editor);
                editor.apply();
            }
            mDatabase.getAccountDao().update(mAccount);
        } else {
            mDatabase.getAccountDao().add(mAccount);
        }
    }
}
