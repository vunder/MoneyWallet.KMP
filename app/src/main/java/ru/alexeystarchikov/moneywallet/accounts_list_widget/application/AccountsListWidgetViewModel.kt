package ru.alexeystarchikov.moneywallet.accounts_list_widget.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class AccountsListWidgetViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    private val _selectedItems = MutableStateFlow<List<UUID>>(emptyList())

    val accounts = database.accountRepo.allWithCurrencyAndBalance
        .map { list ->
            val flag = preferenceAccessor.preserveDecimals
            val accounts = list.onEach { it.currency.setPreserveDecimals(flag) }.toMutableList()

            val order = preferenceAccessor.accountsOrder
            if (order.isNotEmpty()) {
                for ((index, id) in order.withIndex()) {
                    accounts.find { it.account.id == id }?.let {
                        val newIndex = kotlin.math.max(0, kotlin.math.min(index, accounts.size - 1))
                        accounts.remove(it)
                        accounts.add(newIndex, it)
                    }
                }
            }
            accounts
        }
        .combine(_selectedItems) { accounts, selected ->
            val showClosed = preferenceAccessor.showClosedAccounts
            accounts.filter {
                showClosed || it.account.isOpen || selected.isEmpty() || selected.contains(
                    it.account.id
                )
            }
        }

    fun setSelectedItems(value: List<UUID>) = _selectedItems.update { value }
}
