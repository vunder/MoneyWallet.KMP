package ru.alexeystarchikov.moneywallet.dashboard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardScheduledTransactionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardScheduledTransferBinding

class DashboardScheduleAdapter(
    private val mDateFormat: String,
    private val mContextMenuListener: (ScheduledTransactionDetails) -> Unit
) :
    ListAdapter<ScheduledTransactionDetails, DashboardScheduleAdapter.ScheduleHolder>(callback) {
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

    override fun getItemViewType(position: Int): Int {
        val item = getItem(position)
        return if (item.otherTransaction == null) 0 else 1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduleHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        if (viewType == 1)
            return TransferHolder(
                mDateFormat,
                mContextMenuListener,
                ListItemDashboardScheduledTransferBinding.inflate(
                    layoutInflater,
                    parent,
                    false
                )
            )
        return TransactionHolder(
            mDateFormat,
            mContextMenuListener,
            ListItemDashboardScheduledTransactionBinding.inflate(
                layoutInflater,
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(holder: ScheduleHolder, position: Int) =
        holder.bind(getItem(position))

    abstract class ScheduleHolder(
        protected val mDateFormat: String,
        contextMenuListener: (ScheduledTransactionDetails) -> Unit,
        view: View
    ) : RecyclerView.ViewHolder(view) {
        protected lateinit var transaction: ScheduledTransactionDetails

        fun bind(item: ScheduledTransactionDetails) {
            transaction = item
            refreshView()
        }

        abstract fun refreshView()

        init {
            itemView.setOnCreateContextMenuListener { _, _, _ -> contextMenuListener(transaction) }
        }
    }

    class TransactionHolder(
        dateFormat: String,
        contextMenuListener: (ScheduledTransactionDetails) -> Unit,
        private val mBinding: ListItemDashboardScheduledTransactionBinding
    ) : ScheduleHolder(dateFormat, contextMenuListener, mBinding.root) {
        override fun refreshView() {
//            TODO("Not yet implemented")
        }
    }

    class TransferHolder(
        dateFormat: String,
        contextMenuListener: (ScheduledTransactionDetails) -> Unit,
        private val mBinding: ListItemDashboardScheduledTransferBinding
    ) : ScheduleHolder(dateFormat, contextMenuListener, mBinding.root) {
        override fun refreshView() {
//            TODO("Not yet implemented")
        }
    }
}
