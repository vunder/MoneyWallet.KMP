package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import java.util.*
import javax.inject.Inject

class AccountDetailsViewModel @Inject internal constructor(private val mDatabase: MoneyWalletDatabase) : ViewModel() {
    private val mFilterLiveData = MutableLiveData<TransactionFilterModeEnum>()
    private val mLifecycleOwner: LifecycleOwner? = null
    private val mAccount: Account? = null
    private val mTitleData = MutableLiveData<String>()
    private val mBalanceTextData = MutableLiveData<String>()

    fun setAccountId(accountId: UUID) {
//        val accountLive = mDatabase.accountDao.getLive(accountId)
        //        Transformations.switchMap(accountLive, account -> {
//            mAccount = account;
//            mTitleData.postValue(mAccount.getName());
//                    if (mAccount.getType() == AccountType.BankAccount ||
//                            mAccount.getType() == AccountType.CreditCard ||
//                            mAccount.getType() == AccountType.DebitCard) {
//                        mDatabase.getAccountDao().getConfirmedBalance(account.getId()).removeObservers(this);
//                        mDatabase.getAccountDao().getConfirmedBalance(account.getId()).observe(this, balance -> confirmedBalanceTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(balance))));
//                    } else {
//                        confirmedBalanceLayout.setVisibility(View.GONE);
//                    }
//            return null;
//        });
    }

    fun setFilter(value: TransactionFilterModeEnum) {
        mFilterLiveData.postValue(value)
    }

    fun filter(): LiveData<TransactionFilterModeEnum> {
        return mFilterLiveData
    }

    init {
        mFilterLiveData.value = TransactionFilterModeEnum.None
    }
}
