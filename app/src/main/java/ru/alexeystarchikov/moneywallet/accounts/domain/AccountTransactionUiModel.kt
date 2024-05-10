package ru.alexeystarchikov.moneywallet.accounts.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Date
import java.util.UUID

@Immutable
sealed interface AccountTransactionUiModel {
    @Immutable
    data class SeparatorUiModel(val text: String) : AccountTransactionUiModel

    @Immutable
    data class DataUiModel(
        val id: UUID = emptyGuid(),
        val date: TransactionDate = TransactionDate.Unknown,
        val amount: Amount = Amount.Unknown,
        val isConfirmed: Boolean = false,
        val number: String? = null,
        val memo: String? = null,
        val contact: String? = null,
        val hasSplits: Boolean = false,
        val hasLocation: Boolean = false,
        val hasImages: Boolean = false,
        val accountName: String? = null,
        val accountType: AccountType = AccountType.Cash,
        val receiverName: String? = null,
        val categoryName: String? = null,
        val projectName: String? = null,
        val otherAccountName: String? = null,
        val otherAccountType: AccountType? = null,
        val tags: List<String>? = null,
        val balance: AccountBalance = AccountBalance.ZERO
    ) : AccountTransactionUiModel {
        companion object {
            fun from(
                details: TransactionDetails,
                dayMonthProvider: (Date) -> LocalDate,
                yearProvider: (LocalDate) -> Int?,
                dateProvider: (Date) -> String,
                timeProvider: (Date) -> String,
                memoProcessor: MemoProcessor,
                balance: AccountBalance,
                hasReceiver: Boolean = true,
                hasProject: Boolean = true,
                hasMemo: Boolean = true,
                hasTags: Boolean = true
            ): DataUiModel {
                val amountText = details.currency.amountToText(details.transaction.amount)

                val dayMonth = dayMonthProvider(details.transaction.date)
                return DataUiModel(
                    id = details.transaction.id,
                    date = TransactionDate(
                        year = yearProvider(dayMonth),
                        dayMonth = dayMonth,
                        dateText = dateProvider(details.transaction.date),
                        timeText = timeProvider(details.transaction.date),
                        value = details.transaction.date
                    ),
                    amount = when {
                        details.transaction.otherTransactionId != null ->
                            Amount.TransferAmount(
                                amountText,
                                details.transaction.amount,
                                details.transaction.amount >= BigDecimal.ZERO
                            )

                        details.transaction.amount >= BigDecimal.ZERO ->
                            Amount.IncomeAmount(amountText, details.transaction.amount)

                        else -> Amount.ExpenseAmount(amountText, details.transaction.amount)
                    },
                    isConfirmed = details.transaction.isConfirmed,
                    number = details.transaction.number,
                    memo = if (hasMemo) memoProcessor.processTemplates(
                        details.transaction.memo,
                        details.transaction.date
                    ) else null,
                    contact = details.transaction.contact,
                    hasSplits = details.hasSplits,
                    hasLocation = details.hasLocation,
                    hasImages = details.hasImages,
                    accountName = details.accountName,
                    accountType = details.accountType,
                    receiverName = if (hasReceiver) details.receiverName else null,
                    categoryName = details.categoryName,
                    projectName = if (hasProject) details.projectName else null,
                    otherAccountName = details.otherAccountName,
                    otherAccountType = details.otherAccountType,
                    tags = if (hasTags) details.tags?.split('|') else null,
                    balance = balance
                )
            }
        }
    }
}
