package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class AccountGroupListViewModel(
    private val database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    private val accountUiModelFactory: AccountUiModelFactory
) : ViewModel() {
    val accountGroups = combine(
        database.accountRepo.groupsWithDetails,
        preferenceAccessor.preserveDecimalsFlow.flatMapLatest { preserveDecimals ->
            database.currencyDao.observeAll()
                .map { list ->
                    list.forEach { it.setPreserveDecimals(preserveDecimals) }
                    list
                }
        },
        database.currencyRateDao.latestRates()
    ) { groups, currencies, rates ->
        val currencySet = currencies.associateBy { it.id }
        val mainCurrency = currencies.firstOrNull { it.isMain } ?: Currency.UNKNOWN
        val ratesSet = rates.associateBy { it.parentCurrencyId }

        groups.map { g ->
            var groupBalance = BigDecimal.ZERO
            g.accounts.forEach { a ->
                val rate = ratesSet[a.id]?.rate ?: 1.0
                groupBalance = groupBalance.add(a.balance!!.multiply(BigDecimal(rate)))
            }
            AccountGroupUiModel(
                id = g.accountsGroup.id,
                name = g.accountsGroup.name,
                balance = AccountBalance(groupBalance, mainCurrency.amountToText(groupBalance)),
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
