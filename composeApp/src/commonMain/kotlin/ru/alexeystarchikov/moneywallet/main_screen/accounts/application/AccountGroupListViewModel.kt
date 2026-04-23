package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Immutable
@OptIn(ExperimentalCoroutinesApi::class)
class AccountGroupListViewModel(
    private val database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    private val accountUiModelFactory: AccountUiModelFactory,
    private val platform: Platform
) : ViewModel() {
    val accountGroups = combine(
        database.accountRepo.groupsWithDetails,
        database.currencyDao.observeAll(),
        preferenceAccessor.preserveDecimalsFlow,
        database.currencyRateDao.latestRates()
    ) { groups, currencies, preserveDecimals, rates ->
        val currencySet = currencies.associateBy { it.id }
        val mainCurrency = currencies.firstOrNull { it.isMain } ?: Currency.UNKNOWN
        val ratesSet = rates.associateBy { it.parentCurrencyId }

        groups.map { g ->
            var groupBalance = BigDecimal.ZERO
            g.accounts.forEach { a ->
                val rate = ratesSet[a.currencyId]?.rate ?: 1.0
                groupBalance = groupBalance.add(a.balance!!.multiply(BigDecimal.fromDouble(rate)))
            }
            AccountGroupUiModel(
                id = g.accountsGroup.id,
                name = g.accountsGroup.name,
                balance = AccountBalance(
                    groupBalance,
                    groupBalance.formatWith(platform, mainCurrency, preserveDecimals)
                ),
                accounts = g.accounts
                    .map { a ->
                        accountUiModelFactory.create(a, currencySet[a.currencyId] ?: mainCurrency)
                    }
                    .toImmutableList()
            )
        }.toImmutableList()
    }
        .stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    fun deleteGroup(id: Uuid) = viewModelScope.launch {
        database.accountDao.getGroup(id).first()?.let { group ->
            database.accountDao.remove(group)
            GlobalBus.post(DataChangeNotification("AccountsGroup", group))
        }
    }
}
