package ru.alexeystarchikov.moneywallet.accounts

import androidx.recyclerview.widget.RecyclerView.ViewHolder
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemProjectionBinding

class ProjectionHolder(
    private val binding: ListItemProjectionBinding
) : ViewHolder(binding.root) {
    fun bind(schedule: ScheduledTransactionDetails) {
        binding.date.text = schedule.transaction.nextPayDate.toString()
        binding.amount.text = schedule.transaction.amount.toString()
    }
}
