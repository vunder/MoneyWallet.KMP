package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.kosert.flowbus.EventsReceiver
import me.kosert.flowbus.GlobalBus
import me.kosert.flowbus.subscribe
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountGroupUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.SyncNotification
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AccountGroupListViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: TransactionPreferenceAccessor,
    private val accountUiModelFactory: AccountUiModelFactory
) : ViewModel() {
    private val _notificationsFlow = MutableSharedFlow<Int>()
    private val _triggerFlow = merge(flowOf(1), _notificationsFlow)

    val accountGroups = combine(
        _triggerFlow.flatMapLatest { database.accountRepo.groupsWithDetails },
        database.currencyDao.observeAll(),
        database.currencyRateDao.latestRates()
    ) { groups, currencies, rates ->
        val preserveDecimals = preferenceAccessor.preserveDecimals
        currencies.forEach { it.setPreserveDecimals(preserveDecimals) }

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

    val accountGroupsCached =
        accountGroups.stateIn(viewModelScope, SharingStarted.Lazily, persistentListOf())

    fun deleteGroup(id: UUID) = viewModelScope.launch {
        database.accountDao.getGroup(id).first()?.let { group ->
            database.accountDao.remove(group)
            GlobalBus.post(DataChangeNotification("AccountsGroup", group))
        }
    }

    init {
        EventsReceiver()
            .subscribe<SyncNotification> {
                if (it.tableName == "Account")
                    _notificationsFlow.emit(1)
            }
    }
}
