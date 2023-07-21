package ru.alexeystarchikov.moneywallet.accounts

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemProjectionBinding

class AccountProjectionAdapter(
    private val dateFormat: String
) : ListAdapter<ScheduledTransactionDetails, ProjectionHolder>(callback) {
    companion object {
        val callback = object : DiffUtil.ItemCallback<ScheduledTransactionDetails>() {
            override fun areItemsTheSame(
                oldItem: ScheduledTransactionDetails,
                newItem: ScheduledTransactionDetails
            ) =
                oldItem.transaction == newItem.transaction

            override fun areContentsTheSame(
                oldItem: ScheduledTransactionDetails,
                newItem: ScheduledTransactionDetails
            ) =
                oldItem.transaction.amount == newItem.transaction.amount
                        && oldItem.transaction.nextPayDate == newItem.transaction.nextPayDate
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectionHolder =
        ProjectionHolder(
            ListItemProjectionBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            ),
            dateFormat
        )


    override fun onBindViewHolder(holder: ProjectionHolder, position: Int) =
        holder.bind(getItem(position))
}
