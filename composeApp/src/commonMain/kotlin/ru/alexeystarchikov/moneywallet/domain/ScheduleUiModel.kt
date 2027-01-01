package ru.alexeystarchikov.moneywallet.domain

import androidx.compose.runtime.Immutable
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.isLastOccurrence
import ru.alexeystarchikov.moneywallet.helpers.remainingOccurrences
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.ScheduleType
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
    val tags: List<String> = emptyList(),
    val isLastOccurrence: Boolean = false,
    val remainingOccurrences: Int? = null,
    val repeatPeriod: Int? = null,
    val isExecuteAutomatically: Boolean = false
) {
    companion object {
        val EMPTY = ScheduleUiModel()

        suspend fun from(
            details: ScheduleDetails,
            amountText: String,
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
            return ScheduleUiModel(
                id = details.transaction.id,
                isLastOccurrence = details.transaction.isLastOccurrence(),
                remainingOccurrences = details.transaction.remainingOccurrences(),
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
                tags = if (hasTags) details.tags.map { it.name } else emptyList(),
                repeatPeriod = details.transaction.repeatPeriod,
                isExecuteAutomatically = details.transaction.isExecuteAutomatically
            )
        }

        suspend fun from(
            details: ScheduleDetails,
            amountText: String,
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
            amountText,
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
