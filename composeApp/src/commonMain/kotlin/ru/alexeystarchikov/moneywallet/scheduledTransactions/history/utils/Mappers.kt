package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryFormats
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel

fun ScheduleHistoryDetails.toUiModel(formats: HistoryFormats): HistoryItemModel {
    val processingDate = schedule.processingDate!!
    val year = processingDate.year
    return HistoryItemModel(
        id = schedule.id.asString(),
        editMode = schedule.editMode,
        processingDateText = formats.shortDateTime(processingDate),
        year = year,
        receiverName = receiver?.let { it.fullName ?: it.name },
        accountName = account.name,
        amount = when {
            schedule.otherId != null -> Amount.TransferAmount(
                formats.amount(schedule.amount, currency),
                schedule.amount,
                schedule.amount > BigDecimal.ZERO
            )

            schedule.amount > BigDecimal.ZERO -> Amount.IncomeAmount(
                formats.amount(schedule.amount, currency),
                schedule.amount
            )

            else -> Amount.ExpenseAmount(formats.amount(schedule.amount, currency), schedule.amount)
        },
        categoryName = category?.let { it.fullName ?: it.name },
        projectName = project?.let { it.fullName ?: it.name },
        memo = schedule.memo,
        hasSplits = hasSplits,
        otherAccountName = otherAccount?.name,
        type = schedule.type,
        repeatPeriod = schedule.repeatPeriod,
        repeatCount = schedule.repeatCount,
        nextPayDateText = formats.date(schedule.nextPayDate.date),
        plannedDateText = plannedDate?.let { formats.date(it.date) },
        dueText = plannedDate?.let { formats.dateIn(year, it.date) },
        postponedFromText = dueDate?.let { formats.dateIn(year, it.date) },
        postponedToText = formats.dateIn(year, schedule.nextPayDate.date),
        payedCount = schedule.payedCount,
        dateText = formats.dateTime(schedule.date),
        isConfirmed = schedule.isConfirmed,
        number = schedule.number,
        contact = schedule.contact,
        isWorkingDaysOnly = schedule.isWorkingDaysOnly,
        isExecuteAutomatically = schedule.isExecuteAutomatically,
        isGenerateNumber = schedule.isGenerateNumber,
        tags = this.tags,
        hasTransaction = hasTransaction,
        isTransactionDeleted = schedule.executedTransactionId != null && !hasTransaction
    )
}
