package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import java.text.DateFormat
import java.util.Date

abstract class HolderBase(itemView: View) : RecyclerView.ViewHolder(itemView) {
    private val dateTimeFormatter = DateFormat.getDateTimeInstance()
    private val dateFormatter = DateFormat.getDateInstance()

    abstract fun bind(
        schedule: HistoryScheduledTransaction,
        prevSchedule: HistoryScheduledTransaction?
    )

    protected fun formatDateTime(value: Date) = dateTimeFormatter.format(value)
    protected fun formatDate(value: Date) = dateFormatter.format(value)
}
