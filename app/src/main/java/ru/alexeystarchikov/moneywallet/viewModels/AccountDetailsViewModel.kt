package ru.alexeystarchikov.moneywallet.viewModels

import androidx.lifecycle.*
import androidx.paging.Pager
import androidx.paging.PagingConfig
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import java.util.*
import javax.inject.Inject

open class AccountDetailsViewModel @Inject constructor(
    protected val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _accountIdFlow = MutableSharedFlow<UUID>(1)
    private val _accountFlow = _accountIdFlow
        .flatMapLatest(database.accountDao::getWithCurrencyFlow)
    private val _searchPattern = savedStateHandle.getStateFlow("search", "")

    val additionalDetails = _accountFlow
        .filterNotNull()
        .map {
            val result = mutableListOf<Pair<String, String>>()
            mapAdditionalDetails(result, it.account, it.currency)
            if (!it.account.description.isNullOrBlank())
                result.add("description" to it.account.description!!)

            result
        }
    val filter = savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None)
    val hasAnyFiltering = combine(filter, _searchPattern) { filter, pattern ->
        filter.isNotNone || pattern.isNotBlank()
    }

    fun getTransactions() = getCommonParameters()
        .flatMapLatest {
            val factory = database.transactionDao.getForAccount(
                it.first,
                it.second,
                it.third
            )
            val config = PagingConfig(
                enablePlaceholders = true,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50
            )
            Pager(config, pagingSourceFactory = factory.asPagingSourceFactory()).flow
        }

    fun getFilterPanelText() = getCommonParameters()
        .filter { it.second.isNotBlank() || it.third.isNotNone }
        .flatMapLatest {
            combine(
                _accountFlow.filterNotNull().map { account -> account.currency },
                database.transactionDao.getSumForAccount(it.first, it.second, it.third),
                database.transactionDao.getCountForAccount(it.first, it.second, it.third)
            ) { currency, amount, count ->
                currency.amountToText(amount) to count
            }
        }

    fun setSearchPattern(value: String) {
        savedStateHandle["search"] = value
    }

    fun setFilter(value: TransactionFilterModeEnum) {
        savedStateHandle["filter"] = value
    }

    fun resetFilters() {
        setSearchPattern("")
        setFilter(TransactionFilterModeEnum.None)
    }

    fun hasSearchPattern() = _searchPattern.value.isNotBlank()
    fun getSearchPattern() = _searchPattern.value
    fun hasAnyFilter() = hasSearchPattern() || filter.value.isNotNone

    private fun getCommonParameters() = combine(
        _accountIdFlow,
        _searchPattern,
        filter
    ) { id, pattern, filter -> Triple(id, pattern, filter) }


    fun setAccountId(accountId: UUID) {
        viewModelScope.launch {
            _accountIdFlow.emit(accountId)
        }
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

    protected open suspend fun mapAdditionalDetails(
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        viewModelScope.launch {
            database.currencyRepo.mainCurrency.take(1).collect { mainCurrency ->
                if (mainCurrency.id != currency.id) {
                    val rate = database.currencyRateDao.getRateForCurrency(currency.id)
                    result.add("exchange_rate" to "1 ${currency.isoCode} = $rate ${mainCurrency.isoCode}")
                }
            }
        }
    }
}
