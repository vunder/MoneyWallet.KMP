package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.presentation

import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.AccountText
import moneywallet.composeapp.generated.resources.AmountText
import moneywallet.composeapp.generated.resources.CategoryText
import moneywallet.composeapp.generated.resources.ContactText
import moneywallet.composeapp.generated.resources.DateText
import moneywallet.composeapp.generated.resources.IsConfirmedText
import moneywallet.composeapp.generated.resources.MemoText
import moneywallet.composeapp.generated.resources.NumberText
import moneywallet.composeapp.generated.resources.ProjectText
import moneywallet.composeapp.generated.resources.ReceiverText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.category_transfer
import moneywallet.composeapp.generated.resources.recurring_business_days_only
import moneywallet.composeapp.generated.resources.recurring_execute_automatically
import moneywallet.composeapp.generated.resources.recurring_generate_number
import moneywallet.composeapp.generated.resources.recurring_period
import moneywallet.composeapp.generated.resources.recurring_repeat_count
import moneywallet.composeapp.generated.resources.recurring_template
import moneywallet.composeapp.generated.resources.schedule_history_planned_date
import moneywallet.composeapp.generated.resources.splits_text
import moneywallet.composeapp.generated.resources.transaction_editor_field_tags
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain.HistoryItemModel

@Composable
fun buildChangelog(
    item: HistoryItemModel,
    prevItem: HistoryItemModel?,
    includeScheduleFor: Boolean = false
): String =
    buildString {
        if (item.dateText != prevItem?.dateText)
            append(stringResource(Res.string.DateText)).append(": ")
                .append(prevItem?.dateText)
                .append("->")
                .append(item.dateText).appendLine()
        if (item.categoryName != prevItem?.categoryName)
            append(stringResource(Res.string.CategoryText)).append(": ")
                .append(prevItem?.categoryName)
                .append("->")
                .append(item.categoryName).appendLine()
        if (item.projectName != prevItem?.projectName)
            append(stringResource(Res.string.ProjectText)).append(": ")
                .append(prevItem?.projectName)
                .append("->")
                .append(item.projectName).appendLine()
        if (item.hasSplits != prevItem?.hasSplits)
            append(stringResource(Res.string.splits_text)).append(": ")
                .append(prevItem?.hasSplits)
                .append("->")
                .append(item.hasSplits).appendLine()
        if (item.receiverName != prevItem?.receiverName)
            append(stringResource(Res.string.ReceiverText)).append(": ")
                .append(prevItem?.receiverName)
                .append("->")
                .append(item.receiverName).appendLine()
        if (item.accountName != prevItem?.accountName)
            append(stringResource(Res.string.AccountText)).append(": ")
                .append(prevItem?.accountName)
                .append("->")
                .append(item.accountName).appendLine()
        if (item.amount.text != prevItem?.amount?.text)
            append(stringResource(Res.string.AmountText)).append(": ")
                .append(prevItem?.amount?.text)
                .append("->")
                .append(item.amount.text).appendLine()
        if (item.isConfirmed != prevItem?.isConfirmed)
            append(stringResource(Res.string.IsConfirmedText)).append(": ")
                .append(prevItem?.isConfirmed)
                .append("->")
                .append(item.isConfirmed).appendLine()
        if (item.number != prevItem?.number)
            append(stringResource(Res.string.NumberText)).append(": ")
                .append(prevItem?.number)
                .append("->")
                .append(item.number).appendLine()
        if (item.memo != prevItem?.memo)
            append(stringResource(Res.string.MemoText)).append(": ")
                .append(prevItem?.memo)
                .append("->")
                .append(item.memo).appendLine()
        if (item.contact != prevItem?.contact)
            append(stringResource(Res.string.ContactText)).append(": ")
                .append(prevItem?.contact)
                .append("->")
                .append(item.contact).appendLine()
        if (item.otherAccountName != prevItem?.otherAccountName)
            append(
                stringResource(
                    Res.string.category_transfer,
                    "${prevItem?.otherAccountName}->${item.otherAccountName}"
                )
            )
                .appendLine()
        if (item.type != prevItem?.type)
            append(stringResource(Res.string.recurring_template)).append(": ")
                .append(prevItem?.type)
                .append("->")
                .append(item.type).appendLine()
        if (item.repeatPeriod != prevItem?.repeatPeriod)
            append(stringResource(Res.string.recurring_period)).append(": ")
                .append(prevItem?.repeatPeriod)
                .append("->")
                .append(item.repeatPeriod).appendLine()
        if (item.repeatCount != prevItem?.repeatCount)
            append(stringResource(Res.string.recurring_repeat_count)).append(": ")
                .append(prevItem?.repeatCount)
                .append("->")
                .append(item.repeatCount).appendLine()
        if (item.isWorkingDaysOnly != prevItem?.isWorkingDaysOnly)
            append(stringResource(Res.string.recurring_business_days_only)).append(": ")
                .append(prevItem?.isWorkingDaysOnly)
                .append("->")
                .append(item.isWorkingDaysOnly).appendLine()
        if (item.isExecuteAutomatically != prevItem?.isExecuteAutomatically)
            append(stringResource(Res.string.recurring_execute_automatically)).append(": ")
                .append(prevItem?.isExecuteAutomatically)
                .append("->")
                .append(item.isExecuteAutomatically).appendLine()
        if (item.isGenerateNumber != prevItem?.isGenerateNumber)
            append(stringResource(Res.string.recurring_generate_number)).append(": ")
                .append(prevItem?.isGenerateNumber)
                .append("->")
                .append(item.isGenerateNumber).appendLine()
        if (includeScheduleFor && item.nextPayDateText != prevItem?.nextPayDateText)
            append(stringResource(Res.string.schedule_history_planned_date)).append(" ")
                .append(prevItem?.nextPayDateText)
                .append("->")
                .append(item.nextPayDateText).appendLine()
        if ((item.tags.toSet() - (prevItem?.tags ?: emptyList()).toSet()).isNotEmpty())
            append(stringResource(Res.string.transaction_editor_field_tags)).append(" ")
                .append(prevItem?.tags?.joinToString(", "))
                .append("->")
                .append(item.tags.joinToString(", ")).appendLine()
    }.trimEnd()
