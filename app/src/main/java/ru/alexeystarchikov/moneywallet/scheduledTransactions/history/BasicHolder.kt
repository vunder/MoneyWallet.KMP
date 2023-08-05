package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryBinding

class BasicHolder(
    private val binding: ListItemScheduledTransactionHistoryBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: ScheduleHistoryDetails,
        prevSchedule: ScheduleHistoryDetails?
    ) {
        binding.date.text = formatDateTime(schedule.schedule.processingDate!!)
        binding.type.text = schedule.schedule.editMode.name
    }
}
