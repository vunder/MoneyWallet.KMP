package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.combine
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import javax.inject.Inject

@HiltViewModel
class AccountGroupListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val accountUiModelFactory: AccountUiModelFactory
) : ViewModel() {
    val accountGroups = combine(
        database.accountRepo.groupsWithDetails,
        database.currencyDao.observeAll(),
        database.currencyRateDao.latestRates()
    ) { groups, currencies, rates ->
        val currenciesWithDetails = currencies
            .map {
                CurrencyWithRate().apply {
                    currency = it
                    rate = rates.firstOrNull { rate -> rate.parentCurrencyId == it.id }
                }
            }

        Pair(groups.toImmutableList(), currenciesWithDetails.toImmutableList())
    }
}
