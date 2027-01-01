package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.DateTimeFormat
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel

suspend fun ScheduleHistoryDetails.toUiModel(
    formatAmount: (BigDecimal, Currency) -> String,
    dateFormat: DateTimeFormat<LocalDate>,
    dateTimeFormat: DateTimeFormat<LocalDateTime>,
    memoProcessor: MemoProcessor
): HistoryItemModel =
    HistoryItemModel(
        id = schedule.id.asString(),
        editMode = schedule.editMode,
        processingDateText = dateTimeFormat.format(schedule.processingDate!!),
        receiverName = receiver?.let { it.fullName ?: it.name },
        accountName = account.name,
        amount = when {
            schedule.otherId != null -> Amount.TransferAmount(
                formatAmount(schedule.amount, currency),
                schedule.amount,
                schedule.amount > BigDecimal.ZERO
            )

            schedule.amount > BigDecimal.ZERO -> Amount.IncomeAmount(
                formatAmount(schedule.amount, currency),
                schedule.amount
            )

            else -> Amount.ExpenseAmount(formatAmount(schedule.amount, currency), schedule.amount)
        },
        categoryName = category?.name,
        projectName = project?.name,
        memo = if (schedule.editMode == ScheduleEditHistory.Edit) {
            schedule.memo
        } else {
            memoProcessor.processTemplates(
                schedule.memo,
                if (schedule.editMode == ScheduleEditHistory.Execute || schedule.editMode == ScheduleEditHistory.EditAndExecute)
                    schedule.processingDate!!
                else
                    schedule.nextPayDate
            )
        },
        memoTemplate = schedule.memo,
        hasSplits = hasSplits,
        otherAccountName = otherAccount?.name,
        type = schedule.type,
        repeatPeriod = schedule.repeatPeriod,
        repeatCount = schedule.repeatCount,
        nextPayDateText = dateFormat.format(schedule.nextPayDate.date),
        plannedDateText = plannedDate?.let { dateFormat.format(it.date) },
        payedCount = schedule.payedCount,
        dateText = dateTimeFormat.format(schedule.date),
        isConfirmed = schedule.isConfirmed,
        number = schedule.number,
        contact = schedule.contact,
        isWorkingDaysOnly = schedule.isWorkingDaysOnly,
        isExecuteAutomatically = schedule.isExecuteAutomatically,
        isGenerateNumber = schedule.isGenerateNumber,
        tags = this.tags,
        hasTransaction = schedule.executedTransactionId != null
    )
