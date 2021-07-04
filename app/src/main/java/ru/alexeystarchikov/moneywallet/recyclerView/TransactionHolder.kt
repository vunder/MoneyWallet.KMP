package ru.alexeystarchikov.moneywallet.recyclerView

import android.view.View
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.IdHolder
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionBinding
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.helpers.getDateYear
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

class TransactionHolder(
    private val binding: ListItemTransactionBinding,
    dateFormat: String,
    showTime: Boolean,
    private val clickListener: ((Int) -> Unit)?,
    private val longClickListener: ((Int, Int) -> Unit)?
) : RecyclerView.ViewHolder(binding.root), IdHolder {
    private var transaction: Transaction? = null
    private val mDateFormat: SimpleDateFormat
    private val mTimeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val mShowTime: Boolean

    fun bind(
        transaction: Transaction,
        currencies: Dictionary<Int?, Currency>,
        accounts: Dictionary<Int?, String?>,
        accounts1: Dictionary<Int?, Boolean?>,
        receivers: Dictionary<Int?, String?>,
        categories: Dictionary<Int?, String?>,
        projects: Dictionary<Int?, String?>,
        hasSplits: Boolean,
        hasLocation: Boolean,
        hasImages: Boolean,
        isActive: Boolean
    ) {
        this.transaction = transaction
//        binding.root.setBackgroundColor(if (!accounts1[transaction.accountId]!!) 0x20000000 else 0)
//        binding.root.alpha = if (!accounts1[transaction.accountId]!!) 0.2f else 1f
        binding.transactionIconType.setImageResource(
            if (transaction.amount > BigDecimal.ZERO) R.drawable.ic_arrow_income_24dp else R.drawable.ic_arrow_expense_24dp
        )
        binding.transactionIconLocation.visibility = if (hasLocation) View.VISIBLE else View.GONE
        binding.transactionIconImages.visibility = if (hasImages) View.VISIBLE else View.GONE
        binding.transactionIconConfirm.visibility =
            if (transaction.isConfirmed) View.VISIBLE else View.GONE
        val year = this.transaction!!.date.getDateYear()
        if (year != DateTimeHelper.year) {
            binding.transactionDateYear.text = year.toString() //Integer.toString(year));
            binding.transactionDateYear.visibility = View.VISIBLE
        } else {
            binding.transactionDateYear.visibility = View.GONE
        }
        binding.transactionDate.text = mDateFormat.format(this.transaction!!.date)
        if (mShowTime) {
            binding.transactionTime.text = mTimeFormat.format(this.transaction!!.date)
        }
        if (this.transaction!!.number != null && this.transaction!!.number!!.trim { it <= ' ' }
                .isNotEmpty()) {
            binding.transactionNumber.visibility = View.VISIBLE
            binding.transactionNumber.text = this.transaction!!.number!!.trim { it <= ' ' }
        } else {
            binding.transactionNumber.visibility = View.GONE
        }
        binding.transactionAmount.text =
            currencies[this.transaction!!.accountId].amountToText(this.transaction!!.amount)
        binding.transactionAmount.setTextColor(
            ContextCompat.getColor(
                binding.root.context,
                if (this.transaction!!.amount < BigDecimal.ZERO)
                    R.color.amountNegative
                else
                    R.color.amountPositive
            )
        )
        binding.transactionAccountNameOrBalance.text = accounts[this.transaction!!.accountId]
        if (this.transaction!!.receiverId != null) {
            binding.transactionReceiver.text = receivers[this.transaction!!.receiverId]
            binding.transactionReceiver.visibility = View.VISIBLE
        } else {
            binding.transactionReceiver.visibility = View.GONE
        }
        if (this.transaction!!.categoryId != null) {
            binding.transactionCategory.text = categories[this.transaction!!.categoryId]
            binding.transactionCategory.visibility = View.VISIBLE
        } else {
            if (hasSplits) {
                binding.transactionCategory.text =
                    binding.root.context.getString(R.string.has_splits_text)
                binding.transactionCategory.visibility = View.VISIBLE
            } else {
                binding.transactionCategory.visibility = View.GONE
            }
        }
        if (this.transaction!!.projectId != null) {
            binding.transactionProject.text = projects[this.transaction!!.projectId]
            binding.transactionProject.visibility = View.VISIBLE
        } else {
            binding.transactionProject.visibility = View.GONE
        }
        var memo = this.transaction!!.memo?.trim { it <= ' ' }?.removeLineBreaks()
        if (!memo.isNullOrBlank()) {
            memo = MemoTemplatesHelper.processTemplates(
                binding.root.context, memo,
                this.transaction!!.date
            )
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
            itemView.setOnClickListener { clickListener.invoke(transaction!!.id) }
        }
        if (longClickListener != null) {
            itemView.setOnLongClickListener {
                longClickListener.invoke(transaction!!.id, this.bindingAdapterPosition)
                false
            }
        }
        mShowTime = showTime
        binding.transactionTime.visibility = if (mShowTime) View.VISIBLE else View.GONE
        mDateFormat = SimpleDateFormat(dateFormat, Locale.getDefault())
    }

    override val id: Int
        get() = transaction?.id ?: 0
}
