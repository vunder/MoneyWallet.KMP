
package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.uuid.Uuid

@Immutable
data class ScheduleUiModel(
    val id: Uuid = emptyGuid(),
    val date: TransactionDate = TransactionDate.Unknown,
    val amount: Amount = Amount.Unknown,
    val isConfirmed: Boolean = false,
    val number: String? = null,
    val memo: String? = null,
    val contact: String? = null,
    val hasSplits: Boolean = false,
    val accountName: String? = null,
    val accountType: AccountType = AccountType.Cash,
    val receiverName: String? = null,
    val categoryName: String? = null,
    val projectName: String? = null,
    val otherAccountName: String? = null,
    val otherAccountType: AccountType? = null,
    val type: ScheduleType = ScheduleType.None,
    val overdueType: ScheduleOverdue = ScheduleOverdue.Today,
    val tags: List<String> = emptyList()
) {
    companion object {
        val EMPTY = ScheduleUiModel()

        suspend fun from(
            details: ScheduleDetails,
            currencyMultiplier: Double,
            yearProvider: (LocalDateTime) -> Int?,
            dateProvider: (LocalDateTime) -> String,
            overdueProvider: (LocalDate) -> ScheduleOverdue,
            memoProcessor: MemoProcessor,
            hasReceiver: Boolean = true,
            hasProject: Boolean = true,
            hasMemo: Boolean = true,
            hasTags: Boolean = true
        ): ScheduleUiModel {
            val amountText = details.currency.amountToText(details.transaction.amount)

            return ScheduleUiModel(
                id = details.transaction.id,
                date = TransactionDate(
                    year = yearProvider(details.transaction.nextPayDate),
                    dateText = dateProvider(details.transaction.nextPayDate),
                    timeText = "",
                    value = details.transaction.nextPayDate
                ),
                amount = when {
                    details.transaction.otherTransactionId != null ->
                        Amount.TransferAmount(
                            amountText,
                            details.transaction.amount.multiply(
                                BigDecimal.fromDouble(
                                    currencyMultiplier
                                )
                            ),
                            details.transaction.amount >= BigDecimal.ZERO
                        )

                    details.transaction.amount >= BigDecimal.ZERO ->
                        Amount.IncomeAmount(
                            amountText,
                            details.transaction.amount.multiply(
                                BigDecimal.fromDouble(
                                    currencyMultiplier
                                )
                            )
                        )

                    else -> Amount.ExpenseAmount(
                        amountText,
                        details.transaction.amount.multiply(BigDecimal.fromDouble(currencyMultiplier))
                    )
                },
                isConfirmed = details.transaction.isConfirmed,
                number = details.transaction.number,
                memo = if (hasMemo) memoProcessor.processTemplates(
                    details.transaction.memo,
                    details.transaction.nextPayDate
                ) else null,
                contact = details.transaction.contact,
                hasSplits = details.hasSplits,
                accountName = details.accountName,
                accountType = details.accountType,
                receiverName = if (hasReceiver) details.receiverName else null,
                categoryName = details.categoryName,
                projectName = if (hasProject) details.projectName else null,
                otherAccountName = details.otherAccountName,
                otherAccountType = details.otherAccountType,
                type = details.transaction.type,
                overdueType = overdueProvider(details.transaction.nextPayDate.date),
                tags = if (hasTags) details.tags.map { it.name } else emptyList()
            )
        }

        suspend fun from(
            details: ScheduleDetails,
            yearProvider: (LocalDateTime) -> Int?,
            dateProvider: (LocalDateTime) -> String,
            overdueProvider: (LocalDate) -> ScheduleOverdue,
            memoProcessor: MemoProcessor,
            hasReceiver: Boolean = true,
            hasProject: Boolean = true,
            hasMemo: Boolean = true,
            hasTags: Boolean = true
        ): ScheduleUiModel = from(
            details,
            1.0,
            yearProvider,
            dateProvider,
            overdueProvider,
            memoProcessor,
            hasReceiver,
            hasProject,
            hasMemo,
            hasTags
        )
    }
}
