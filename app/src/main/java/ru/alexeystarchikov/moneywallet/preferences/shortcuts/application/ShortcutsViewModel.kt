package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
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
                database.accountRepo.getWithCurrency(item.transaction.accountId)
                    ?: AccountWithCurrency().apply {
                        account = Account()
                        currency = Currency.UNKNOWN
                    }
            val amountText = account.currency.amountToText(item.transaction.amount)
            val shortcut = ShortcutData(
                item.id,
                item.shortText,
                item.longText,
                TransactionUiModel.DataUiModel(
                    id = item.transaction.id,
                    date = TransactionDate.Unknown,
                    amount = when {
                        item.transaction.otherTransactionId != null ->
                            Amount.TransferAmount(
                                amountText,
                                item.transaction.amount,
                                item.transaction.amount >= BigDecimal.ZERO
                            )

                        item.transaction.amount > BigDecimal.ZERO ->
                            Amount.IncomeAmount(amountText, item.transaction.amount)

                        else -> Amount.ExpenseAmount(amountText, item.transaction.amount)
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
                    projectName = database.projectDao[item.transaction.projectId]?.name
                )
            )
            result.add(shortcut)
        }

        return@map result
    }

    fun pinShortcut(id: String) = provider.pin(id)

    fun removeShortcut(id: String) {
        provider.remove(id)
        refreshList()
    }

    fun refreshList() = _updatesFlow.update { it + 1 }
}
