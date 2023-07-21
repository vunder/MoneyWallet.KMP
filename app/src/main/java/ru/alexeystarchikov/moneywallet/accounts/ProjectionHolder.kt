package ru.alexeystarchikov.moneywallet.accounts

import androidx.recyclerview.widget.RecyclerView.ViewHolder
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemProjectionBinding
import java.text.SimpleDateFormat
import java.util.Locale

class ProjectionHolder(
    private val binding: ListItemProjectionBinding,
    dateFormat: String
) : ViewHolder(binding.root) {
    private val dateFormatter = SimpleDateFormat(dateFormat, Locale.getDefault())

    fun bind(schedule: ScheduledTransactionDetails) {
        binding.date.text = dateFormatter.format(schedule.transaction.nextPayDate)
        binding.amount.text = schedule.currency?.amountToText(schedule.transaction.amount)
    }
}
