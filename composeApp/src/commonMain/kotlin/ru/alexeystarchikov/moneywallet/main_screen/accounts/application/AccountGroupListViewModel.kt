package ru.alexeystarchikov.moneywallet.main_screen.accounts.application

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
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
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountRates
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

@Immutable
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
        database.currencyRateDao.actualRates()
    ) { groups, currencies, preserveDecimals, rates ->
        val currencySet = currencies.associateBy { it.id }
        val mainCurrency = currencies.firstOrNull { it.isMain } ?: Currency.UNKNOWN
        val accountRates = AccountRates(rates)
        fun format(value: BigDecimal) = value.formatWith(platform, mainCurrency, preserveDecimals)

        groups.map { g ->
            // Accounts excluded from the balance count too: the total is the sum of the group's rows
            val groupBalance = g.accounts.fold(BigDecimal.ZERO) { acc, a -> acc + accountRates.convert(a) }
            AccountGroupUiModel(
                id = g.accountsGroup.id,
                name = g.accountsGroup.name,
                balance = AccountBalance(groupBalance, format(groupBalance)),
                accounts = g.accounts
                    .map { a ->
                        accountUiModelFactory.createRow(
                            account = a,
                            currency = currencySet[a.currencyId] ?: mainCurrency,
                            mainCurrency = mainCurrency,
                            rates = accountRates,
                            formatMain = ::format
                        )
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
