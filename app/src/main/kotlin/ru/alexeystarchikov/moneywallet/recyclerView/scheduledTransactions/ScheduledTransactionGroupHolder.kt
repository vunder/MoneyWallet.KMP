package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Currency

class ScheduledTransactionGroupHolder internal constructor(inflater: LayoutInflater, parent: ViewGroup?) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_scheduled_transaction_group, parent, false)) {
    private val mTitleTextView: TextView = itemView.findViewById(R.id.schedule_group_title)
    private val mAmountTextView: TextView = itemView.findViewById(R.id.schedule_group_amount)

    fun bind(item: ScheduleHeader, currency: Currency) {
        mTitleTextView.text = item.GroupTitle
        mAmountTextView.text = currency.amountToText(item.Amount)
    }
}
