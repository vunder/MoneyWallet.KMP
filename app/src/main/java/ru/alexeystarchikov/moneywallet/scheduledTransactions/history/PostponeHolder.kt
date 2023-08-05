package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryPostponeBinding
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction

class PostponeHolder(
    private val binding: ListItemScheduledTransactionHistoryPostponeBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: HistoryScheduledTransaction,
        prevSchedule: HistoryScheduledTransaction?
    ) {
        binding.processingDate.text = formatDateTime(schedule.processingDate!!)
        binding.nextDate.text = formatDate(schedule.nextPayDate)
    }
}
