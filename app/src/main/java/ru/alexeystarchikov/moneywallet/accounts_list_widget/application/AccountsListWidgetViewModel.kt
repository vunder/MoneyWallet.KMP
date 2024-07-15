package ru.alexeystarchikov.moneywallet.accounts_list_widget.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Currency
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class AccountsListWidgetViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val accountUiModelFactory: AccountUiModelFactory
) : ViewModel() {
    private val _selectedItems = MutableStateFlow<List<UUID>>(emptyList())

    val accounts = combine(
        database.accountRepo.allWithBalance.map { it.toMutableList() },
        database.currencyRepo.observeAll.map { list ->
            val flag = preferenceAccessor.preserveDecimals
            list
                .onEach { it.setPreserveDecimals(flag) }
                .associateBy { it.id }
        },
        preferenceAccessor.showClosedAccountsFlow,
        _selectedItems
    ) { accounts, currencies, showClosed, selected ->
        val order = preferenceAccessor.accountsOrder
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
            .filter { showClosed || it.isOpen || selected.isEmpty() || selected.contains(it.id) }
            .map { accountUiModelFactory.create(it, currencies[it.currencyId] ?: Currency.UNKNOWN) }
    }

    fun setSelectedItems(value: List<UUID>) = _selectedItems.update { value }
}
