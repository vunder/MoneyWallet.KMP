package ru.alexeystarchikov.moneywallet.accounts.domain

import androidx.compose.runtime.Immutable
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.models.AccountType
import kotlin.uuid.Uuid

@Immutable
sealed interface AccountTransactionUiModel {
    @Immutable
    data class SeparatorUiModel(val text: String) : AccountTransactionUiModel

    @Immutable
    data class DataUiModel(
        val id: Uuid = emptyGuid(),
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
        val balance: AccountBalance? = null
    ) : AccountTransactionUiModel {
        companion object {
            fun from(
                platform: Platform,
                preserveDecimals: Boolean,
                details: TransactionDetails,
                yearProvider: (LocalDateTime) -> Int?,
                dateProvider: (LocalDateTime) -> String,
                timeProvider: (LocalDateTime) -> String,
                balance: AccountBalance?,
                hasReceiver: Boolean = true,
                hasProject: Boolean = true,
                hasMemo: Boolean = true,
                hasTags: Boolean = true
            ): DataUiModel {
                val amountText = details.transaction.amount.formatWith(
                    platform,
                    details.currency,
                    preserveDecimals
                )

                return DataUiModel(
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
                                details.transaction.amount,
                                details.transaction.amount >= BigDecimal.ZERO
                            )

                        details.transaction.amount >= BigDecimal.ZERO ->
                            Amount.IncomeAmount(amountText, details.transaction.amount)

                        else -> Amount.ExpenseAmount(amountText, details.transaction.amount)
                    },
                    isConfirmed = details.transaction.isConfirmed,
                    number = details.transaction.number,
                    memo = if (hasMemo) details.transaction.memo else null,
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
