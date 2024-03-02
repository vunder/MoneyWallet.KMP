package ru.alexeystarchikov.moneywallet.accounts

import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.databinding.ListItemProjectionHeaderBinding
import java.text.SimpleDateFormat
import java.util.Locale

class ProjectionHeaderHolder(
    private val binding: ListItemProjectionHeaderBinding,
) : RecyclerView.ViewHolder(binding.root) {
    private val dateFormatter = SimpleDateFormat("LLLL yyyy", Locale.getDefault())

    fun bind(header: ProjectionModel.ProjectionHeader) {
        binding.periodHeader.text = dateFormatter.format(header.date)
        binding.periodAmount.text = header.currency.amountToText(header.amount)
        binding.periodBalance.text = header.currency.amountToText(header.balance)
    }
}
