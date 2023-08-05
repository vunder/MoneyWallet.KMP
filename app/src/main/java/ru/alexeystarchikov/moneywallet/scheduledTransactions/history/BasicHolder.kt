package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import ru.alexeystarchikov.moneywallet.databinding.ListItemScheduledTransactionHistoryBinding
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction

class BasicHolder(
    private val binding: ListItemScheduledTransactionHistoryBinding
) : HolderBase(binding.root) {
    override fun bind(
        schedule: HistoryScheduledTransaction,
        prevSchedule: HistoryScheduledTransaction?
    ) {
        binding.date.text = dateFormatter.format(schedule.processingDate!!)
        binding.type.text = schedule.editMode.name
    }
}
