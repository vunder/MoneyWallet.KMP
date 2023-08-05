package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistorySkipBinding

class SkipHolder(
    private val binding: ListItemScheduledTransactionHistorySkipBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: ScheduleHistoryDetails,
        prevSchedule: ScheduleHistoryDetails?
    ) {
        binding.processingDate.text = formatDateTime(schedule.schedule.processingDate!!)
        binding.nextDate.text = formatDate(schedule.schedule.nextPayDate)
    }
}
