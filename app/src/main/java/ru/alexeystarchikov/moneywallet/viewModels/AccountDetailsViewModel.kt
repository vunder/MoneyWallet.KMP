package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import java.util.*
import javax.inject.Inject

open class AccountDetailsViewModel @Inject constructor(protected val mDatabase: MoneyWalletDatabase) :
    ViewModel() {
    private val mFilterLiveData = MutableLiveData<TransactionFilterModeEnum>()
    private val mAccount: Account? = null
    private val mTitleData = MutableLiveData<String>()
    private val mBalanceTextData = MutableLiveData<String>()
    private val mAccountIdFlow = MutableStateFlow<UUID?>(null)
    protected val mAccountDataFlow = mAccountIdFlow
        .filterNotNull()
        .flatMapLatest(mDatabase.accountDao::getWithCurrencyFlow)

    val additionalDetails = mAccountDataFlow
        .filterNotNull()
        .mapLatest {
            val result = mutableListOf<Pair<String, String>>()
            mapAdditionalDetails(result, it.account, it.currency)
            if (!it.account.description.isNullOrBlank())
                result.add("description" to it.account.description!!)

            result
        }

    fun setAccountId(accountId: UUID) {
        viewModelScope.launch { mAccountIdFlow.emit(accountId) }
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

    protected open suspend fun mapAdditionalDetails(
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        viewModelScope.launch {
            mDatabase.currencyRepo.mainCurrency(viewModelScope).take(1).collect { mainCurrency ->
                if (mainCurrency.id != currency.id) {
                    mDatabase.currencyRateDao.getLatestCurrencyRate(currency.id)
                        ?.let { latestRate ->
                            result.add("exchange_rate" to "1 ${currency.isoCode} = ${latestRate.rate} ${mainCurrency.isoCode}")
                        }
                }
            }
        }
    }

    init {
        mFilterLiveData.value = TransactionFilterModeEnum.None
    }
}
