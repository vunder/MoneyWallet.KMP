package ru.alexeystarchikov.moneywallet.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardScheduleBinding

class DashboardScheduleAdapter(
    private val mDateFormat: String,
    private val mContextMenuListener: (ScheduledTransactionDetails) -> Unit
) :
    ListAdapter<ScheduledTransactionDetails, ScheduleHolder>(callback) {
    companion object {
        val callback = object : DiffUtil.ItemCallback<ScheduledTransactionDetails>() {
            override fun areItemsTheSame(
                oldItem: ScheduledTransactionDetails,
                newItem: ScheduledTransactionDetails
            ) =
                oldItem == newItem

            override fun areContentsTheSame(
                oldItem: ScheduledTransactionDetails,
                newItem: ScheduledTransactionDetails
            ) =
                oldItem.transaction.id == newItem.transaction.id
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduleHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        return ScheduleHolder(
            mDateFormat,
            mContextMenuListener,
            ListItemDashboardScheduleBinding.inflate(
                layoutInflater,
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ScheduleHolder, position: Int) =
        holder.bind(getItem(position))
}
