package ru.alexeystarchikov.moneywallet.accounts

import android.view.View
import androidx.recyclerview.widget.RecyclerView.ViewHolder
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.ListItemProjectionBinding
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Locale

class ProjectionHolder(
    private val binding: ListItemProjectionBinding,
    dateFormat: String
) : ViewHolder(binding.root) {
    private val dateFormatter = SimpleDateFormat(dateFormat, Locale.getDefault())

    fun bind(schedule: ScheduledTransactionDetails) {
        val year = schedule.transaction.date.getDateYear()
        if (year != DateTimeHelper.year) {
            binding.transactionDateYear.text = year.toString()
            binding.transactionDateYear.visibility = View.VISIBLE
        } else {
            binding.transactionDateYear.visibility = View.GONE
        }
        binding.transactionDate.text = dateFormatter.format(schedule.transaction.nextPayDate)
        binding.transactionAmount.text =
            schedule.currency?.amountToText(schedule.transaction.amount)
        binding.transactionAccountName.text = schedule.account?.name
        binding.transactionProject.text = schedule.project?.fullName
        binding.transactionProject.visibility =
            if (schedule.project?.fullName.isNullOrBlank()) View.GONE else View.VISIBLE
        if (schedule.otherAccount == null) {
            binding.transactionCategory.text = schedule.category?.fullName
            binding.transactionCategory.visibility =
                if (schedule.category?.fullName.isNullOrBlank()) View.GONE else View.VISIBLE
        } else {
            binding.transactionCategory.text = if (schedule.transaction.amount > BigDecimal.ZERO)
                itemView.context.getString(R.string.transfer_source, schedule.otherAccount?.name)
            else
                itemView.context.getString(R.string.transfer_dest, schedule.otherAccount?.name)
        }
        binding.transactionReceiver.text = schedule.receiver?.name
        binding.transactionReceiver.visibility =
            if (schedule.receiver?.name.isNullOrBlank()) View.GONE else View.VISIBLE
        binding.transactionMemo.text = MemoTemplatesHelper.processTemplates(
            itemView.context,
            schedule.transaction.memo,
            schedule.transaction.date
        )
        binding.transactionMemo.visibility =
            if (schedule.transaction.memo.isNullOrBlank()) View.GONE else View.VISIBLE
    }
}
