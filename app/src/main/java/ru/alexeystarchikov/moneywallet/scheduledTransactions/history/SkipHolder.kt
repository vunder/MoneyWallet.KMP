package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistorySkipBinding
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction

class SkipHolder(
    private val binding: ListItemScheduledTransactionHistorySkipBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: HistoryScheduledTransaction,
        prevSchedule: HistoryScheduledTransaction?
    ) {
        binding.processingDate.text = formatDateTime(schedule.processingDate!!)
        binding.nextDate.text = formatDate(schedule.nextPayDate)
    }
}
