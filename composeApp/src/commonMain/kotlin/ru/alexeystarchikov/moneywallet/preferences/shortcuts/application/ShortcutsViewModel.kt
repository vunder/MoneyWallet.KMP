package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.ViewModel
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutData
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider

class ShortcutsViewModel(
    private val provider: ShortcutsProvider,
    private val database: IMoneyWalletDatabase,
    private val platform: Platform,
    private val transactionPreferences: TransactionPreferenceAccessor
) : ViewModel() {
    private val _updatesFlow = MutableStateFlow(0)

    fun shortcuts() = _updatesFlow.map {
        val data = provider.getShortcuts()
        val result = ArrayList<ShortcutData>()
        for (item in data) {
            val account =
                database.accountRepo.getWithBalance(item.transaction.accountId) ?: Account()
            val currency = database.currencyDao.get(account.currencyId) ?: Currency.UNKNOWN
            val preserveDecimals = transactionPreferences.preserveDecimalsFlow.first()
            val amountText =
                item.transaction.amount.formatWith(platform, currency, preserveDecimals)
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
                    accountName = account.name,
                    accountType = account.type,
                    receiverName = database.receiverDao.get(item.transaction.receiverId)?.let { it.fullName ?: it.name },
                    categoryName = database.categoryDao.getFlow(item.transaction.categoryId)
                        .first()?.name,
                    projectName = database.projectDao.get(item.transaction.projectId)?.name,
                    tags = item.tags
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
