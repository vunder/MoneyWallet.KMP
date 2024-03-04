package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.preferences.ShortcutsInfo
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutData
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import java.math.BigDecimal
import javax.inject.Inject

@HiltViewModel
class ShortcutsViewModel @Inject constructor(
    private val provider: ShortcutsProvider,
    private val database: MoneyWalletDatabase,
) : ViewModel() {
    private val _updatesFlow = MutableStateFlow(0)

    fun shortcuts() = _updatesFlow.map {
        val data = provider.getShortcuts()
        val result = ArrayList<ShortcutData>()
        for (item in data) {
            val account =
                database.accountRepo.getWithCurrency(item.transaction.accountId) ?: continue
            val otherAccount = if (item.transaction.otherTransactionId != null)
                database.accountDao[database.transactionDao[item.transaction.otherTransactionId!!]?.accountId
                    ?: emptyGuid()]
            else
                null
            val amountText = account.currency.amountToText(item.transaction.amount)
            val shortcut = ShortcutData(
                item.id,
                item.shortText,
                item.longText,
                TransactionUiModel(
                    id = item.transaction.id,
                    date = TransactionDate.Unknown,
                    amount = when {
                        item.transaction.otherTransactionId != null ->
                            Amount.TransferAmount(
                                amountText,
                                item.transaction.amount >= BigDecimal.ZERO
                            )

                        item.transaction.amount >= BigDecimal.ZERO ->
                            Amount.IncomeAmount(amountText)

                        else -> Amount.ExpenseAmount(amountText)
                    },
                    isConfirmed = item.transaction.isConfirmed,
                    number = item.transaction.number,
                    memo = item.transaction.memo,
                    contact = item.transaction.contact,
                    hasSplits = database.transactionDao.hasSplits(item.transaction.id),
                    hasLocation = database.transactionDao.hasLocation(item.transaction.id),
                    hasImages = database.transactionDao.hasImages(item.transaction.id),
                    accountName = account.account.name,
                    accountType = account.account.type,
                    receiverName = database.receiverDao[item.transaction.receiverId]?.name,
                    categoryName = database.categoryDao[item.transaction.categoryId]?.name,
                    projectName = database.projectDao[item.transaction.projectId]?.name,
                    otherAccountName = otherAccount?.name,
                    otherAccountType = otherAccount?.type
                )
            )
            result.add(shortcut)
        }

        return@map result
    }

    fun getData(id: String): ShortcutsInfo? = provider.getShortcuts().firstOrNull { it.id == id }

    fun pinShortcut(id: String) {
        val data = provider.getShortcuts().firstOrNull { it.id == id } ?: return
        provider.pin(data)
    }

    fun removeShortcut(id: String) {
        provider.remove(id)
        refreshList()
    }

    private fun refreshList() = _updatesFlow.update { it + 1 }
}
