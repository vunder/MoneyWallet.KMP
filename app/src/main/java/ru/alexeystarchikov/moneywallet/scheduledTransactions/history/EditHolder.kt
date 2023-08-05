package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.view.View
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryEditBinding
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import java.math.BigDecimal

class EditHolder(
    private val binding: ListItemScheduledTransactionHistoryEditBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: ScheduleHistoryDetails,
        prevSchedule: ScheduleHistoryDetails?
    ) {
        binding.processingDate.text = formatDateTime(schedule.schedule.processingDate!!)

        bindChangelog(schedule, prevSchedule)

        if (schedule.otherTransaction == null) {
            binding.scheduleCategory.text = schedule.category?.fullName
            binding.scheduleCategory.visibility =
                if (schedule.category != null) View.VISIBLE else View.GONE
        } else {
            binding.scheduleCategory.text = itemView.context.getString(
                if (schedule.schedule.amount < BigDecimal.ZERO) R.string.transfer_dest else R.string.transfer_source,
                schedule.otherAccount?.name ?: "???"
            )
            binding.scheduleCategory.visibility = View.VISIBLE
        }
        binding.scheduleReceiver.text = schedule.receiver?.name
        binding.scheduleReceiver.visibility =
            if (schedule.receiver != null) View.VISIBLE else View.GONE
        binding.scheduleProject.text = schedule.project?.fullName
        binding.scheduleProject.visibility =
            if (schedule.project != null) View.VISIBLE else View.GONE

        binding.scheduleAmount.text = schedule.currency.amountToText(schedule.schedule.amount)
        binding.scheduleMemo.text = MemoTemplatesHelper.processTemplates(
            itemView.context,
            schedule.schedule.memo,
            schedule.schedule.nextPayDate
        )
        binding.scheduleAccount.text = schedule.account.name
    }

    private fun bindChangelog(
        schedule: ScheduleHistoryDetails,
        prevSchedule: ScheduleHistoryDetails?
    ) {
        val builder = StringBuilder(500)
        if (schedule.schedule.date != prevSchedule?.schedule?.date)
            builder.append("Date: ")
                .append(if (prevSchedule?.schedule?.date != null) formatDateTime(prevSchedule.schedule.date) else null)
                .append("->")
                .append(formatDateTime(schedule.schedule.date)).appendLine()
        if (schedule.category != prevSchedule?.category)
            builder.append("Category: ")
                .append(prevSchedule?.category?.fullName)
                .append("->")
                .append(schedule.category?.fullName).appendLine()
        if (schedule.project != prevSchedule?.project)
            builder.append("Project: ")
                .append(prevSchedule?.project?.fullName)
                .append("->")
                .append(schedule.project?.fullName).appendLine()
        if (schedule.hasSplits != prevSchedule?.hasSplits)
            builder.append("HasSplits: ")
                .append(prevSchedule?.hasSplits)
                .append("->")
                .append(schedule.hasSplits).appendLine()
        if (schedule.receiver != prevSchedule?.receiver)
            builder.append("Receiver: ")
                .append(prevSchedule?.receiver?.name)
                .append("->")
                .append(schedule.receiver?.name).appendLine()
        if (schedule.account != prevSchedule?.account)
            builder.append("Account: ")
                .append(prevSchedule?.account?.name)
                .append("->")
                .append(schedule.account.name).appendLine()
        if (schedule.schedule.amount != prevSchedule?.schedule?.amount)
            builder.append("Amount: ")
                .append(prevSchedule?.schedule?.amount)
                .append("->")
                .append(schedule.schedule.amount).appendLine()
        if (schedule.schedule.isConfirmed != prevSchedule?.schedule?.isConfirmed)
            builder.append("IsConfirmed: ")
                .append(prevSchedule?.schedule?.isConfirmed)
                .append("->")
                .append(schedule.schedule.isConfirmed).appendLine()
        if (schedule.schedule.number != prevSchedule?.schedule?.number)
            builder.append("Number: ")
                .append(prevSchedule?.schedule?.number)
                .append("->")
                .append(schedule.schedule.number).appendLine()
        if (schedule.schedule.memo != prevSchedule?.schedule?.memo)
            builder.append("Memo: ")
                .append(prevSchedule?.schedule?.memo)
                .append("->")
                .append(schedule.schedule.memo).appendLine()
        if (schedule.schedule.contact != prevSchedule?.schedule?.contact)
            builder.append("Contact: ")
                .append(prevSchedule?.schedule?.contact)
                .append("->")
                .append(schedule.schedule.contact).appendLine()
        if (schedule.schedule.otherId != prevSchedule?.schedule?.otherId)
            builder.append("Other: ")
                .append(prevSchedule?.schedule?.otherId)
                .append("->")
                .append(schedule.schedule.otherId).appendLine()
        if (schedule.schedule.type != prevSchedule?.schedule?.type)
            builder.append("Type: ")
                .append(prevSchedule?.schedule?.type)
                .append("->")
                .append(schedule.schedule.type).appendLine()
        if (schedule.schedule.repeatPeriod != prevSchedule?.schedule?.repeatPeriod)
            builder.append("RepeatPeriod: ")
                .append(prevSchedule?.schedule?.repeatPeriod)
                .append("->")
                .append(schedule.schedule.repeatPeriod).appendLine()
        if (schedule.schedule.repeatCount != prevSchedule?.schedule?.repeatCount)
            builder.append("RepeatCount: ")
                .append(prevSchedule?.schedule?.repeatCount)
                .append("->")
                .append(schedule.schedule.repeatCount).appendLine()
        if (schedule.schedule.isWorkingDaysOnly != prevSchedule?.schedule?.isWorkingDaysOnly)
            builder.append("isWorkingDaysOnly: ")
                .append(prevSchedule?.schedule?.isWorkingDaysOnly)
                .append("->")
                .append(schedule.schedule.isWorkingDaysOnly).appendLine()
        if (schedule.schedule.isExecuteAutomatically != prevSchedule?.schedule?.isExecuteAutomatically)
            builder.append("isExecuteAutomatically: ")
                .append(prevSchedule?.schedule?.isExecuteAutomatically)
                .append("->")
                .append(schedule.schedule.isExecuteAutomatically).appendLine()
        if (schedule.schedule.isGenerateNumber != prevSchedule?.schedule?.isGenerateNumber)
            builder.append("isGenerateNumber: ")
                .append(prevSchedule?.schedule?.isGenerateNumber)
                .append("->")
                .append(schedule.schedule.isGenerateNumber).appendLine()

        binding.changelog.text = builder.toString().trimEnd()
    }
}
