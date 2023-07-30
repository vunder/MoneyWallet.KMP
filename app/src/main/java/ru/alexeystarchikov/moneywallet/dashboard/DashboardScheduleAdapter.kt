package ru.alexeystarchikov.moneywallet.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardScheduleBinding
import java.util.UUID

class DashboardScheduleAdapter(
    private val mDateFormat: String,
    private val mContextMenuListener: (ScheduledTransactionDetails) -> Unit,
    private val clickHandler: (UUID) -> Unit
) : ListAdapter<ScheduledTransactionDetails, ScheduleHolder>(callback) {
    companion object {
        val callback = object : DiffUtil.ItemCallback<ScheduledTransactionDetails>() {
            override fun areItemsTheSame(
                oldItem: ScheduledTransactionDetails,
                newItem: ScheduledTransactionDetails
            ) = oldItem.transaction.id == newItem.transaction.id

            override fun areContentsTheSame(
                oldItem: ScheduledTransactionDetails,
                newItem: ScheduledTransactionDetails
            ) =
                oldItem.transaction.amount.subtract(newItem.transaction.amount).abs().toDouble() > 1e-6
                        && oldItem.transaction.receiverId == newItem.transaction.receiverId
                        && oldItem.transaction.categoryId == newItem.transaction.categoryId
                        && oldItem.transaction.projectId == newItem.transaction.projectId
                        && oldItem.transaction.otherTransactionId == newItem.transaction.otherTransactionId
                        && oldItem.transaction.date == newItem.transaction.date
                        && oldItem.transaction.memo == newItem.transaction.memo
                        && oldItem.transaction.type == newItem.transaction.type
                        && oldItem.transaction.nextPayDate == newItem.transaction.nextPayDate
                        && oldItem.transaction.repeatPeriod == newItem.transaction.repeatPeriod
                        && oldItem.transaction.repeatPeriod == newItem.transaction.repeatCount
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduleHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        return ScheduleHolder(
            mDateFormat,
            mContextMenuListener,
            clickHandler,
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
