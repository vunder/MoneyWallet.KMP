package ru.alexeystarchikov.moneywallet.accounts

import android.view.View
import androidx.recyclerview.widget.RecyclerView.ViewHolder
import ru.alexeystarchikov.moneywallet.R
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

    fun bind(data: ProjectionModel.ProjectionData) {
        val year = data.date.getDateYear()
        if (year != DateTimeHelper.year) {
            binding.transactionDateYear.text = year.toString()
            binding.transactionDateYear.visibility = View.VISIBLE
        } else {
            binding.transactionDateYear.visibility = View.GONE
        }
        binding.transactionDate.text = dateFormatter.format(data.date)
        binding.transactionAmount.text = data.currency.amountToText(data.amount)
        binding.transactionAccountName.text = data.account
        binding.transactionProject.text = data.project
        binding.transactionProject.visibility =
            if (data.project.isNullOrBlank()) View.GONE else View.VISIBLE
        if (data.otherAccount.isNullOrBlank()) {
            binding.transactionCategory.text = data.category
            binding.transactionCategory.visibility =
                if (data.category.isNullOrBlank()) View.GONE else View.VISIBLE
        } else {
            binding.transactionCategory.text = if (data.amount > BigDecimal.ZERO)
                itemView.context.getString(R.string.transfer_source, data.otherAccount)
            else
                itemView.context.getString(R.string.transfer_dest, data.otherAccount)
        }
        binding.transactionReceiver.text = data.receiver
        binding.transactionReceiver.visibility =
            if (data.receiver.isNullOrBlank()) View.GONE else View.VISIBLE
        binding.transactionMemo.text = MemoTemplatesHelper.processTemplates(
            itemView.context,
            data.memo,
            data.date
        )
        binding.transactionMemo.visibility =
            if (data.memo.isNullOrBlank()) View.GONE else View.VISIBLE
    }
}
