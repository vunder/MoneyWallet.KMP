package ru.alexeystarchikov.moneywallet.ViewModels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.AccountDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair;
import ru.alexeystarchikov.moneywallet.models.AccountsGroup;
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
            }
            if (mGroup == null) {
                mGroup = new AccountsGroup();
                mAccounts = new ArrayList<>();
            }
            raiseName(mGroup.getName());
            raiseAccount(mAccounts);
        }
        mChanged = false;
    }

    public void addAccount(Account account) {
        if (account == null) {
            return;
        }

        mChanged = true;
        mAccounts.add(account);
        raiseAccount(mAccounts);
    }

    public void deleteAccount(Account account) {
        if (account == null) {
            return;
        }

        mChanged = true;
        for (Account item : mAccounts) {
            if (item.getId() == account.getId()) {
                mAccounts.remove(item);
                break;
            }
        }
        raiseAccount(mAccounts);
    }

    public void save() {
        if (mChanged) {
            AccountDao dao = mDatabase.getAccountDao();
            mGroup.setName(mNameData.getValue());
            if (mGroup.getId() > 0) {
                dao.update(mGroup);
            } else {
                long id = dao.add(mGroup);
                mGroup.setId((int) id);
            }
            dao.clearGroup(mGroup.getId());
            for (Account account : mAccounts) {
                AccountGroupPair pair = new AccountGroupPair(mGroup.getId(), account.getId());
                dao.add(pair);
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

    private void raiseAccount(List<Account> accounts) {
        mAccountsData.postValue(new ArrayList<>(accounts));
    }
}
