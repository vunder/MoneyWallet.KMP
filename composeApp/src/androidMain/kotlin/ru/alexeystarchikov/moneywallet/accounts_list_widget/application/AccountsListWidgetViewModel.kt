package ru.alexeystarchikov.moneywallet.accounts_list_widget.application

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@ExperimentalCoroutinesApi
@OptIn(ExperimentalUuidApi::class)
class AccountsListWidgetViewModel(
    database: MoneyWalletDatabase,
    applicationPreferenceAccessor: ApplicationPreferenceAccessor,
    transactionPreferenceAccessor: TransactionPreferenceAccessor,
    private val accountUiModelFactory: AccountUiModelFactory
) : ViewModel() {
    private val _selectedItems = MutableStateFlow<List<Uuid>>(emptyList())

    val accounts = combine(
        database.accountRepo.allWithBalance.map { it.toMutableList() },
        transactionPreferenceAccessor.preserveDecimalsFlow.flatMapLatest { preserveDecimals ->
            database.currencyRepo.observeAll.map { list ->
                list
                    .onEach { it.setPreserveDecimals(preserveDecimals) }
                    .associateBy { it.id }
            }
        },
        applicationPreferenceAccessor.showClosedAccountsFlow,
        _selectedItems,
        applicationPreferenceAccessor.accountsOrderFlow
    ) { accounts, currencies, showClosed, selected, order ->
        if (order.isNotEmpty()) {
            for ((index, id) in order.withIndex()) {
                accounts.find { it.id == id }?.let {
                    val newIndex = kotlin.math.max(0, kotlin.math.min(index, accounts.size - 1))
                    accounts.remove(it)
                    accounts.add(newIndex, it)
                }
            }
        }
        accounts
            .filter { showClosed || it.isOpen || (selected.contains(it.id)) }
            .map { accountUiModelFactory.create(it, currencies[it.currencyId] ?: Currency.UNKNOWN) }
    }

    fun setSelectedItems(value: List<Uuid>) = _selectedItems.update { value }
}
