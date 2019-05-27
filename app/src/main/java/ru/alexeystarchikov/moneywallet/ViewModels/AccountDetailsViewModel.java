package ru.alexeystarchikov.moneywallet.ViewModels;

import javax.inject.Inject;

import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import androidx.lifecycle.ViewModel;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.TransactionFilterModeEnum;

public class AccountDetailsViewModel extends ViewModel {

    @Inject
    AccountDetailsViewModel(MoneyWalletDatabase database) {
        mDatabase = database;
        mFilterLiveData.setValue(TransactionFilterModeEnum.None);
    }

    private TransactionFilterModeEnum mFilter;
    private MutableLiveData<TransactionFilterModeEnum> mFilterLiveData = new MutableLiveData<>();
    private MoneyWalletDatabase mDatabase;
    private LifecycleOwner mLifecycleOwner;
    private Account mAccount;
    private MutableLiveData<String> mTitleData = new MutableLiveData<>();
    private MutableLiveData<String> mBalanceTexteData = new MutableLiveData<>();

    public void setAccountId(int accountId) {
        LiveData<Account> accountLive = mDatabase.getAccountDao().getLive(accountId);
//        Transformations.switchMap(accountLive, account -> {
//            mAccount = account;
//            mTitleData.postValue(mAccount.getName());
//                    if (mAccount.getType() == AccountType.BankAccount ||
//                            mAccount.getType() == AccountType.CreditCard ||
//                            mAccount.getType() == AccountType.DebitCard) {
//                        mDatabase.getAccountDao().getConfirmedBalance(account.getId()).removeObservers(this);
//                        mDatabase.getAccountDao().getConfirmedBalance(account.getId()).observe(getViewLifecycleOwner(), balance -> confirmedBalanceTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(balance))));
//                    } else {
//                        confirmedBalanceLayout.setVisibility(View.GONE);
//                    }
//            return null;
//        });
    }

    public void setFilter(TransactionFilterModeEnum value) {
        mFilter = value;
        mFilterLiveData.postValue(value);
    }

    public LiveData<TransactionFilterModeEnum> filter() {
        return mFilterLiveData;
    }

}
