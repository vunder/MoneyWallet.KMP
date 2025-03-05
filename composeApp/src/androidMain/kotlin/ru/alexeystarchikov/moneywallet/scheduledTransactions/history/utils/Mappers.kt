package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toDate
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import java.math.BigDecimal
import java.text.DateFormat
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
fun ScheduleHistoryDetails.toUiModel(
    dateFormat: DateFormat,
    dateTimeFormat: DateFormat,
    memoProcessor: MemoProcessor
): HistoryItemModel =
    HistoryItemModel(
        id = schedule.id.asString(),
        editMode = schedule.editMode,
        processingDateText = dateTimeFormat.format(schedule.processingDate!!.toDate()),
        receiverName = receiver?.name,
        accountName = account.name,
        amount = when {
            schedule.otherId != null -> Amount.TransferAmount(currency.amountToText(schedule.amount), schedule.amount, schedule.amount > BigDecimal.ZERO)
            schedule.amount > BigDecimal.ZERO -> Amount.IncomeAmount(currency.amountToText(schedule.amount), schedule.amount)
            else ->  Amount.ExpenseAmount(currency.amountToText(schedule.amount), schedule.amount)
        },
        categoryName = category?.name,
        projectName = project?.name,
        memo = memoProcessor.processTemplates(
            schedule.memo,
            if (schedule.editMode == ScheduleEditHistory.Execute || schedule.editMode == ScheduleEditHistory.EditAndExecute)
                schedule.processingDate!!
            else
                schedule.nextPayDate
        ),
        hasSplits = hasSplits,
        otherAccountName = otherAccount?.name,
        type = schedule.type,
        repeatPeriod = schedule.repeatPeriod,
        repeatCount = schedule.repeatCount,
        nextPayDateText = dateFormat.format(schedule.nextPayDate.toDate()),
        payedCount = schedule.payedCount,
        dateText = dateTimeFormat.format(schedule.date.toDate()),
        isConfirmed = schedule.isConfirmed,
        number = schedule.number,
        contact = schedule.contact,
        isWorkingDaysOnly = schedule.isWorkingDaysOnly,
        isExecuteAutomatically = schedule.isExecuteAutomatically,
        isGenerateNumber = schedule.isGenerateNumber,
        tags = this.tags,
        hasTransaction = schedule.executedTransactionId != null
    )
