package ru.alexeystarchikov.moneywallet.Accounts

import android.view.View
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionBinding
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

class TransactionHolder internal constructor(private val binding: ListItemTransactionBinding, dateFormat: String, showTime: Boolean,
                                             clickListener: OnIdClickListener?,
                                             longClickListener: OnIdClickListener?) : RecyclerView.ViewHolder(binding.root) {
    private var transaction: Transaction? = null
    private val mDateFormat: SimpleDateFormat
    private val mTimeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val mShowTime: Boolean
    fun bind(transaction: Transaction,
             balance: BigDecimal?,
             currencies: Dictionary<Int?, Currency>,
             receivers: Dictionary<Int?, String?>,
             categories: Dictionary<Int?, String?>,
             projects: Dictionary<Int?, String?>,
             hasSplits: Boolean,
             hasLocation: Boolean,
             hasImages: Boolean,
             isActive: Boolean) {
        this.transaction = transaction
        binding.transactionIconType.setImageResource(
                if (transaction.amount > BigDecimal.ZERO) R.drawable.ic_arrow_income_24dp else R.drawable.ic_arrow_expense_24dp)
        binding.transactionIconLocation.visibility = if (hasLocation) View.VISIBLE else View.GONE
        binding.transactionIconImages.visibility = if (hasImages) View.VISIBLE else View.GONE
        binding.transactionIconConfirm.visibility = if (transaction.isConfirmed) View.VISIBLE else View.GONE
        val year = DateTimeHelper.getYear(transaction.date)
        if (year != DateTimeHelper.getYear()) {
            binding.transactionDateYear.text = year.toString() //Integer.toString(year));
            binding.transactionDateYear.visibility = View.VISIBLE
        } else {
            binding.transactionDateYear.visibility = View.GONE
        }
        binding.transactionDate.text = mDateFormat.format(transaction.date)
        if (mShowTime) {
            binding.transactionTime.text = mTimeFormat.format(transaction.date)
        }
        if (transaction.number != null && transaction.number!!.trim { it <= ' ' }.isNotEmpty()) {
            binding.transactionNumber.visibility = View.VISIBLE
            binding.transactionNumber.text = transaction.number!!.trim { it <= ' ' }
        } else {
            binding.transactionNumber.visibility = View.GONE
        }
        binding.transactionAmount.text = currencies[transaction.accountId].amountToText(transaction.amount)
        if (transaction.amount < BigDecimal.ZERO) {
            binding.transactionAmount.setTextColor(ContextCompat.getColor(itemView.context, R.color.amountNegative))
        } else {
            binding.transactionAmount.setTextColor(ContextCompat.getColor(itemView.context, R.color.amountPositive))
        }
        if (balance != null) {
            binding.transactionAccountNameOrBalance.text = currencies[transaction.accountId].amountToText(balance)
            binding.transactionAccountNameOrBalance.visibility = View.VISIBLE
        } else {
            binding.transactionAccountNameOrBalance.visibility = View.GONE
        }
        if (transaction.receiverId != null) {
            binding.transactionReceiver.text = receivers[transaction.receiverId]
            binding.transactionReceiver.visibility = View.VISIBLE
        } else {
            binding.transactionReceiver.visibility = View.GONE
        }
        if (transaction.categoryId != null) {
            binding.transactionCategory.text = categories[transaction.categoryId]
            binding.transactionCategory.visibility = View.VISIBLE
        } else {
            if (hasSplits) {
                binding.transactionCategory.text = itemView.context.getString(R.string.has_splits_text)
                binding.transactionCategory.visibility = View.VISIBLE
            } else {
                binding.transactionCategory.visibility = View.GONE
            }
        }
        if (transaction.projectId != null) {
            binding.transactionProject.text = projects[transaction.projectId]
            binding.transactionProject.visibility = View.VISIBLE
        } else {
            binding.transactionProject.visibility = View.GONE
        }
        var memo = if (transaction.memo != null) transaction.memo!!.trim { it <= ' ' }.replace("\r", "\r\n").replace("\r\n\n", "\r\n") else ""
        if (memo.isNotEmpty()) {
            memo = MemoTemplatesHelper.processTemplates(itemView.context, memo,
                    transaction.date)
            binding.transactionMemo.text = memo
            binding.transactionMemo.visibility = View.VISIBLE
        } else {
            binding.transactionMemo.visibility = View.GONE
        }
        itemView.isActivated = isActive
        binding.selectionIcon.visibility = if (isActive) View.VISIBLE else View.GONE
    }

    init {
        if (clickListener != null) {
            itemView.setOnClickListener { clickListener.onClick(transaction!!.id.toLong()) }
        }
        if (longClickListener != null) {
            itemView.setOnLongClickListener {
                longClickListener.onClick(transaction!!.id.toLong())
                false
            }
        }
        mShowTime = showTime
        binding.transactionTime.visibility = if (mShowTime) View.VISIBLE else View.GONE
        mDateFormat = SimpleDateFormat(dateFormat, Locale.getDefault())
    }
}