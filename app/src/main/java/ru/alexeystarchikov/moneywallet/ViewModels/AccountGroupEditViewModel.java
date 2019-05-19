package ru.alexeystarchikov.moneywallet.ViewModels;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.AccountsGroup;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class AccountGroupEditViewModel extends ViewModel {

    private MoneyWalletDatabase mDatabase;
    private AccountsGroup mGroup;
    private boolean mChanged;
    private MutableLiveData<String> mNameData = new MutableLiveData<>();

    @Inject
    AccountGroupEditViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
    }

    public void setGroupId(int id) {
        if (mGroup == null || mGroup.getId() != id) {
            mGroup = id > 0
                    ? mDatabase.getAccountDao().getGroup(id)
                    : new AccountsGroup();
            raiseName(mGroup.getName());
        }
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
