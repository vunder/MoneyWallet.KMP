package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.view.View
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryEditAndExecuteBinding
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import java.math.BigDecimal

class EditAndExecuteHolder(
    private val binding: ListItemScheduledTransactionHistoryEditAndExecuteBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: ScheduleHistoryDetails,
        prevSchedule: ScheduleHistoryDetails? // Must be current schedule, not previous history item
    ) {
        binding.processingDate.text = formatDateTime(schedule.schedule.processingDate!!)
        if (prevSchedule != null) {
            binding.plannedDate.text = formatDate(prevSchedule.schedule.nextPayDate)
            binding.plannedDateLayout.visibility = View.VISIBLE
        } else {
            binding.plannedDateLayout.visibility = View.GONE
        }

        bindChangelog(schedule, prevSchedule)

        if (schedule.otherTransaction == null) {
            binding.scheduleCategory.text =
                if (schedule.hasSplits)
                    getString(R.string.has_splits_text)
                else
                    schedule.category?.fullName
            binding.scheduleCategory.visibility =
                if (schedule.hasSplits || schedule.category != null) View.VISIBLE else View.GONE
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
        binding.scheduleProject.text =
            if (schedule.hasSplits)
                getString(R.string.has_splits_text)
            else
                schedule.project?.fullName
        binding.scheduleProject.visibility =
            if (schedule.hasSplits || schedule.project != null) View.VISIBLE else View.GONE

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
            builder.append(getString(R.string.DateText)).append(": ")
                .append(if (prevSchedule?.schedule?.date != null) formatDateTime(prevSchedule.schedule.date) else null)
                .append("->")
                .append(formatDateTime(schedule.schedule.date)).appendLine()
        if (schedule.category != prevSchedule?.category)
            builder.append(getString(R.string.CategoryText)).append(": ")
                .append(prevSchedule?.category?.fullName)
                .append("->")
                .append(schedule.category?.fullName).appendLine()
        if (schedule.project != prevSchedule?.project)
            builder.append(getString(R.string.ProjectText)).append(": ")
                .append(prevSchedule?.project?.fullName)
                .append("->")
                .append(schedule.project?.fullName).appendLine()
        if (schedule.hasSplits != prevSchedule?.hasSplits)
            builder.append(getString(R.string.splits_text)).append(": ")
                .append(prevSchedule?.hasSplits)
                .append("->")
                .append(schedule.hasSplits).appendLine()
        if (schedule.receiver != prevSchedule?.receiver)
            builder.append(getString(R.string.ReceiverText)).append(": ")
                .append(prevSchedule?.receiver?.name)
                .append("->")
                .append(schedule.receiver?.name).appendLine()
        if (schedule.account != prevSchedule?.account)
            builder.append(getString(R.string.AccountText)).append(": ")
                .append(prevSchedule?.account?.name)
                .append("->")
                .append(schedule.account.name).appendLine()
        if (schedule.schedule.amount != prevSchedule?.schedule?.amount)
            builder.append(getString(R.string.AmountText)).append(": ")
                .append(prevSchedule?.schedule?.amount)
                .append("->")
                .append(schedule.schedule.amount).appendLine()
        if (schedule.schedule.isConfirmed != prevSchedule?.schedule?.isConfirmed)
            builder.append(getString(R.string.IsConfirmedText)).append(": ")
                .append(prevSchedule?.schedule?.isConfirmed)
                .append("->")
                .append(schedule.schedule.isConfirmed).appendLine()
        if (schedule.schedule.number != prevSchedule?.schedule?.number)
            builder.append(getString(R.string.NumberText)).append(": ")
                .append(prevSchedule?.schedule?.number)
                .append("->")
                .append(schedule.schedule.number).appendLine()
        if (schedule.schedule.memo != prevSchedule?.schedule?.memo)
            builder.append(getString(R.string.MemoText)).append(": ")
                .append(prevSchedule?.schedule?.memo)
                .append("->")
                .append(schedule.schedule.memo).appendLine()
        if (schedule.schedule.contact != prevSchedule?.schedule?.contact)
            builder.append(getString(R.string.ContactText)).append(": ")
                .append(prevSchedule?.schedule?.contact)
                .append("->")
                .append(schedule.schedule.contact).appendLine()
        if (schedule.otherAccount != prevSchedule?.otherAccount)
            builder.append(getString(R.string.category_transfer)).append("Other: ")
                .append(prevSchedule?.otherAccount?.name)
                .append("->")
                .append(schedule.otherAccount?.name).appendLine()
        if (schedule.schedule.type != prevSchedule?.schedule?.type)
            builder.append(getString(R.string.recurring_template)).append(": ")
                .append(prevSchedule?.schedule?.type)
                .append("->")
                .append(schedule.schedule.type).appendLine()
        if (schedule.schedule.repeatPeriod != prevSchedule?.schedule?.repeatPeriod)
            builder.append(getString(R.string.recurring_period)).append(": ")
                .append(prevSchedule?.schedule?.repeatPeriod)
                .append("->")
                .append(schedule.schedule.repeatPeriod).appendLine()
        if (schedule.schedule.repeatCount != prevSchedule?.schedule?.repeatCount)
            builder.append(getString(R.string.recurring_repeat_count)).append(": ")
                .append(prevSchedule?.schedule?.repeatCount)
                .append("->")
                .append(schedule.schedule.repeatCount).appendLine()
        if (schedule.schedule.isWorkingDaysOnly != prevSchedule?.schedule?.isWorkingDaysOnly)
            builder.append(getString(R.string.recurring_business_days_only)).append(": ")
                .append(prevSchedule?.schedule?.isWorkingDaysOnly)
                .append("->")
                .append(schedule.schedule.isWorkingDaysOnly).appendLine()
        if (schedule.schedule.isExecuteAutomatically != prevSchedule?.schedule?.isExecuteAutomatically)
            builder.append(getString(R.string.recurring_execute_automatically)).append(": ")
                .append(prevSchedule?.schedule?.isExecuteAutomatically)
                .append("->")
                .append(schedule.schedule.isExecuteAutomatically).appendLine()
        if (schedule.schedule.isGenerateNumber != prevSchedule?.schedule?.isGenerateNumber)
            builder.append(getString(R.string.recurring_generate_number)).append(": ")
                .append(prevSchedule?.schedule?.isGenerateNumber)
                .append("->")
                .append(schedule.schedule.isGenerateNumber).appendLine()
        if (schedule.schedule.nextPayDate != prevSchedule?.schedule?.nextPayDate)
            builder.append(getString(R.string.schedule_history_planned_date)).append(": ")
                .append(if (prevSchedule?.schedule?.nextPayDate != null) formatDate(prevSchedule.schedule.nextPayDate) else null)
                .append("->")
                .append(formatDate(schedule.schedule.nextPayDate)).appendLine()

        binding.changelog.text = builder.toString().trimEnd()
    }

    private fun getString(resId: Int) =
        itemView.context.getString(resId)
}
