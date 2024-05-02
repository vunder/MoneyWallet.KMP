package ru.alexeystarchikov.moneywallet.accounts_list_widget.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import javax.inject.Inject

@HiltViewModel
class AccountsListWidgetViewModel @Inject constructor(
    private val database: MoneyWalletDatabase,
    private val preferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val accounts = database.accountRepo.allWithCurrencyAndBalance
        .map { list ->
            val flag = preferenceAccessor.preserveDecimals
            val accounts = list.onEach { it.currency.setPreserveDecimals(flag) }.toMutableList()

            val order = preferenceAccessor.accountsOrder
            val showClosed = preferenceAccessor.showClosedAccounts
            if (order.isNotEmpty()) {
                for ((index, id) in order.withIndex()) {
                    accounts.find { it.account.id == id }?.let {
                        val newIndex = kotlin.math.max(0, kotlin.math.min(index, accounts.size - 1))
                        accounts.remove(it)
                        accounts.add(newIndex, it)
                    }
                }
            }
            accounts.filter { showClosed || it.account.isOpen }
        }
}
