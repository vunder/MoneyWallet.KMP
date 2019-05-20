package ru.alexeystarchikov.moneywallet.ViewModels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountsGroup;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class AccountGroupEditViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;
    private AccountsGroup mGroup;
    private List<Account> mAccounts;
    private boolean mChanged;
    private MutableLiveData<String> mNameData = new MutableLiveData<>();
    private MutableLiveData<List<Account>> mAccountsData = new MutableLiveData<>();

    @Inject
    AccountGroupEditViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    public void setGroupId(int id) {
        if (mGroup == null || mGroup.getId() != id) {
            if (id > 0) {
                mGroup = mDatabase.getAccountDao().getGroup(id);
                mAccounts = mDatabase.getAccountDao().getGroupAccounts(id);
            } else {
                mGroup = new AccountsGroup();
                mAccounts = new ArrayList<>();
            }
            raiseName(mGroup.getName());
            mAccountsData.postValue(mAccounts);
        }
    }

    public void addAccount(Account account) {
        mChanged = true;
        mAccounts.add(account);
        mAccountsData.postValue(mAccounts);
    }

    public void save() {
        if (mChanged) {
            mGroup.setName(mNameData.getValue());
            if (mGroup.getId() > 0) {
                long id = mDatabase.getAccountDao().add(mGroup);
                mGroup.setId((int) id);
            } else {
                mDatabase.getAccountDao().update(mGroup);
            }
        }
        mChanged = false;
    }

    public LiveData<String> name() {
        return mNameData;
    }

    public LiveData<List<Account>> accounts() {
        return mAccountsData;
    }

    public boolean hadChanged() {
        return mChanged;
    }

    public void discartChanges() {
        mChanged = false;
    }

    public void raiseName(String value) {
        mChanged = mChanged || StringUtils.textChanged(mNameData.getValue(), value);
        mNameData.postValue(value != null ? value : "");
    }
}
