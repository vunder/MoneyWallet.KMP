package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Stable
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.AccountType
import java.math.BigDecimal
import java.util.Date
import java.util.UUID

@Stable
data class TransactionUiModel(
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
    val otherAccountType: AccountType? = null
) {
    companion object {
        fun from(
            details: TransactionDetails,
            yearProvider: (Date) -> Int?,
            dateProvider: (Date) -> String,
            timeProvider: (Date) -> String,
            memoProcessor: MemoProcessor
        ): TransactionUiModel {
            val amountText = details.currency.amountToText(details.transaction.amount)

            return TransactionUiModel(
                id = details.transaction.id,
                date = TransactionDate(
                    year = yearProvider(details.transaction.date),
                    dateText = dateProvider(details.transaction.date),
                    timeText = timeProvider(details.transaction.date),
                    value = details.transaction.date
                ),
                amount = when {
                    details.transaction.otherTransactionId != null ->
                        Amount.TransferAmount(
                            amountText,
                            details.transaction.amount >= BigDecimal.ZERO
                        )

                    details.transaction.amount >= BigDecimal.ZERO ->
                        Amount.IncomeAmount(amountText)

                    else -> Amount.ExpenseAmount(amountText)
                },
                isConfirmed = details.transaction.isConfirmed,
                number = details.transaction.number,
                memo = memoProcessor.processTemplates(details.transaction.memo, details.transaction.date),
                contact = details.transaction.contact,
                hasSplits = details.hasSplits,
                hasLocation = details.hasLocation,
                hasImages = details.hasImages,
                accountName = details.accountName,
                accountType = details.accountType,
                receiverName = details.receiverName,
                categoryName = details.categoryName,
                projectName = details.projectName,
                otherAccountName = details.otherAccountName,
                otherAccountType = details.otherAccountType
            )
        }
    }
}
