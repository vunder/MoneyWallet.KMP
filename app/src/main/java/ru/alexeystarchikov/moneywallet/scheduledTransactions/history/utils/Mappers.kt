package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel
import java.text.DateFormat

fun ScheduleHistoryDetails.toUiModel(
    dateFormat: DateFormat,
    dateTimeFormat: DateFormat,
    memoProcessor: MemoProcessor
): HistoryItemModel =
    HistoryItemModel(
        id = schedule.id.asString(),
        editMode = schedule.editMode,
        processingDateText = dateTimeFormat.format(schedule.processingDate!!),
        receiverName = receiver?.name,
        accountName = account.name,
        amountText = currency.amountToText(schedule.amount),
        categoryName = category?.name,
        projectName = project?.name,
        memo = memoProcessor.processTemplates(schedule.memo, schedule.nextPayDate),
        hasSplits = hasSplits,
        otherAccountName = otherAccount?.name,
        type = schedule.type,
        repeatPeriod = schedule.repeatPeriod,
        repeatCount = schedule.repeatCount,
        nextPayDate = schedule.nextPayDate,
        nextPayDateText = dateFormat.format(schedule.nextPayDate),
        payedCount = schedule.payedCount,
        dateText = dateTimeFormat.format(schedule.date),
        isConfirmed = schedule.isConfirmed,
        number = schedule.number,
        contact = schedule.contact,
        isWorkingDaysOnly = schedule.isWorkingDaysOnly,
        isExecuteAutomatically = schedule.isExecuteAutomatically,
        isGenerateNumber = schedule.isGenerateNumber,
        isTransfer = schedule.otherId != null,
        amount = schedule.amount
    )
