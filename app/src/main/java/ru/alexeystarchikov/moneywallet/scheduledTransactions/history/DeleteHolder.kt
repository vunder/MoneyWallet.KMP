package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryDeleteBinding

class DeleteHolder(
    private val binding: ListItemScheduledTransactionHistoryDeleteBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: ScheduleHistoryDetails,
        prevSchedule: ScheduleHistoryDetails?
    ) {
        binding.processingDate.text = formatDateTime(schedule.schedule.processingDate!!)
    }
}
