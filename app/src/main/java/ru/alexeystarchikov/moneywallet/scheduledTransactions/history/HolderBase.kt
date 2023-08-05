package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import java.text.DateFormat

abstract class HolderBase(itemView: View) : RecyclerView.ViewHolder(itemView) {
    protected val dateFormatter = DateFormat.getDateTimeInstance()

    abstract fun bind(
        schedule: HistoryScheduledTransaction,
        prevSchedule: HistoryScheduledTransaction?
    )
}
