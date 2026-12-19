package ru.alexeystarchikov.moneywallet.accounts.accountWidget.application

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.accounts.application.observeAccountPickerItems
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.orderedBy
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerItem
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.uuid.Uuid

class AccountWidgetViewModel(
    private val database: IMoneyWalletDatabase,
    applicationPreferenceAccessor: ApplicationPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    platform: Platform
) : ViewModel() {
    /** Accounts in the user's order. The widget can't show an account without a known currency. */
    val accounts: Flow<ImmutableList<AccountPickerItem>> = combine(
        database.accountRepo.allWithBalance,
        database.observeAccountPickerItems(
            platform,
            transactionPreferenceAccessor.preserveDecimalsFlow
        ),
        database.currencyRepo.observeAll,
        applicationPreferenceAccessor.showClosedAccountsFlow,
        applicationPreferenceAccessor.accountsOrderFlow
    ) { accounts, items, currencies, showClosed, order ->
        val itemById = items.associateBy { it.id }
        val currencyIds = currencies.map { it.id }.toSet()
        accounts
            .filter { showClosed || it.isOpen }
            .orderedBy(order)
            .filter { it.currencyId in currencyIds }
            .mapNotNull { itemById[it.id] }
            .toImmutableList()
    }

    suspend fun getAccountWithCurrency(accountId: Uuid): Pair<Account, Currency>? {
        val account = database.accountRepo.allWithBalance.first().find { it.id == accountId }
            ?: return null
        val currency = database.currencyRepo.observeAll.first().find { it.id == account.currencyId }
            ?: return null
        return account to currency
    }
}
