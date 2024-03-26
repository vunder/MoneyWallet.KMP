package ru.alexeystarchikov.moneywallet.viewModels

import android.util.Log
import androidx.lifecycle.*
import androidx.paging.Pager
import androidx.paging.PagingConfig
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

open class AccountDetailsViewModel @Inject constructor(
    protected val database: MoneyWalletDatabase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _accountIdFlow = MutableSharedFlow<UUID>(1)
    private val _accountFlow = _accountIdFlow
        .flatMapLatest(database.accountDao::getWithCurrencyFlow)
        .filterNotNull()
        .onEach {
            if (it.hasNoCurrency())
                it.currency = Currency.UNKNOWN
        }
        .onEach {
            val balance = database.accountDao.getBalance(it.account.id)
            if (it.account.balance == null || it.account.balance!!.subtract(balance).abs()
                    .toDouble() > 1e-6
            ) {
                Log.d(
                    "account details",
                    "viewmodel: [${it.account.name}] Updating balance from ${it.account.balance} to $balance"
                )
                it.account.balance = balance
                database.accountDao.update(it.account)
                it.account.balance = null
            }
        }
        .filter { it.account.balance != null }
        .shareIn(viewModelScope, SharingStarted.Lazily, 1)
    private val _searchPattern = savedStateHandle.getStateFlow("search", "")

    val accountFlow = _accountFlow.onEach { Log.d("account details", "viewmodel: accountFlow") }
    val additionalDetails = _accountFlow
        .map {
            val result = mutableListOf<Pair<String, String>>()
            mapAdditionalDetails(result, it.account, it.currency)
            if (!it.account.description.isNullOrBlank())
                result.add("description" to it.account.description!!)

            result
        }
    val filter = savedStateHandle.getStateFlow("filter", TransactionFilterModeEnum.None)
    val hasAnyFiltering = combine(_accountFlow, filter, _searchPattern) { _, filter, pattern ->
        filter.isNotNone || pattern.isNotBlank()
    }
    val hasProjection
        get() = _accountIdFlow.flatMapLatest { database.accountDao.hasProjection(it) }

    fun getTransactions() = getCommonParameters()
        .flatMapLatest {
            val factory = database.transactionDao.getForAccount(
                it.first,
                it.second,
                it.third
            )
            val config = PagingConfig(
                enablePlaceholders = false,
                prefetchDistance = 50,
                pageSize = 25,
                initialLoadSize = 50,
                maxSize = 200 // Must be at least pageSize + 2*prefetchDist
            )
            Pager(
                config,
                pagingSourceFactory = factory.asPagingSourceFactory(),
//                remoteMediator = object : RemoteMediator<Int, Transaction>() {
//                    override suspend fun load(
//                        loadType: LoadType,
//                        state: PagingState<Int, Transaction>
//                    ): MediatorResult {
//                        Log.d("details", "mediator $loadType $state")
//                        return MediatorResult.Success(state.isEmpty())
//                    }
//                }
            ).flow
        }

    fun getFilterPanelText() = getCommonParameters()
        .filter { it.second.isNotBlank() || it.third.isNotNone }
        .flatMapLatest {
            combine(
                _accountFlow.map { account -> account.currency },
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
        Log.d("account details", "resetFilters")
        setSearchPattern("")
        setFilter(TransactionFilterModeEnum.None)
    }

    fun hasSearchPattern() = _searchPattern.value.isNotBlank()
    fun getSearchPattern() = _searchPattern.value
    fun hasAnyFilter() = hasSearchPattern() || filter.value.isNotNone

    private fun getCommonParameters() = combine(
        _accountFlow.onEach {
            Log.d(
                "account details",
                "viewmodel getCommonParameters._accountFlow $it"
            )
        },
        _searchPattern.onEach {
            Log.d(
                "account details",
                "viewmodel getCommonParameters._searchPattern $it"
            )
        },
        filter.onEach { Log.d("account details", "viewmodel getCommonParameters.filter $it") }
    ) { account, pattern, filter -> Triple(account.account.id, pattern, filter) }


    fun setAccountId(accountId: UUID) {
        _accountIdFlow.tryEmit(accountId)
    }

    protected open suspend fun mapAdditionalDetails(
        result: MutableList<Pair<String, String>>,
        account: Account,
        currency: Currency
    ) {
        if (!currency.isMain)
            database.currencyRepo.mainCurrency.take(1).collect { mainCurrency ->
                if (mainCurrency.id != currency.id) {
                    val rate = database.currencyRateDao.getRateForCurrency(currency.id)
                    result.add("exchange_rate" to "1 ${currency.isoCode} = $rate ${mainCurrency.isoCode}")
                    result.add(
                        "exchange_rate_balance" to mainCurrency.amountToText(
                            account.balance!!.multiply(BigDecimal.valueOf(rate))
                        )
                    )
                }
            }
    }
}
