package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.flow
import ru.alexeystarchikov.moneywallet.application.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutData
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class ShortcutsViewModel @Inject constructor(
    private val provider: ShortcutsProvider,
    private val preferenceAccessor: PreferenceAccessor,
    private val database: MoneyWalletDatabase,
    private val memoProcessor: MemoProcessor
) : ViewModel() {
    fun shortcuts() = flow {
        val data = provider.getShortcuts()
        val result = ArrayList<ShortcutData>()
        val dateFormat = SimpleDateFormat(
            preferenceAccessor.dateFormat,
            Locale.getDefault()
        )
        val timeFormat = SimpleDateFormat(
            preferenceAccessor.timeFormat,
            Locale.getDefault()
        )
        for (item in data) {
            val account = database.accountRepo.getWithCurrency(item.transaction.accountId) ?: continue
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
                    date = TransactionDate(
                        item.transaction.date.getDateYear(),
                        dateFormat.format(item.transaction.date),
                        if (preferenceAccessor.showTime)
                            timeFormat.format(item.transaction.date)
                        else
                            "",
                        item.transaction.date
                    ),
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
                    memo = memoProcessor.processTemplates(
                        item.transaction.memo,
                        item.transaction.date
                    ),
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
        emit(result)
    }
}
