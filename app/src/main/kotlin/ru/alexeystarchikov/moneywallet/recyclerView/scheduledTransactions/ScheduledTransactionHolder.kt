package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import android.app.Activity
import android.view.ContextMenu
import android.view.ContextMenu.ContextMenuInfo
import android.view.LayoutInflater
import android.view.View
import android.view.View.OnCreateContextMenuListener
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

class ScheduledTransactionHolder(
        inflater: LayoutInflater,
        parent: ViewGroup,
        addMargins: Boolean,
        dateFormat: String,
        private val clickListener: ((Long) -> Unit)?
) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_scheduled_transaction, parent, false)), OnCreateContextMenuListener {
    private val mYearTextView: TextView = itemView.findViewById(R.id.schedule_date_year)
    private val mDateTextView: TextView = itemView.findViewById(R.id.schedule_date)
    private val mIconTextView: ImageView = itemView.findViewById(R.id.schedule_icon)
    private val mAmountTextView: TextView = itemView.findViewById(R.id.schedule_amount)
    private val mAccountTextView: TextView = itemView.findViewById(R.id.schedule_account)
    private val mReceiverTextView: TextView = itemView.findViewById(R.id.schedule_receiver)
    private val mCategoryTextView: TextView = itemView.findViewById(R.id.schedule_category)
    private val mProjectTextView: TextView = itemView.findViewById(R.id.schedule_project)
    private val mMemoTextView: TextView = itemView.findViewById(R.id.schedule_memo)
    private val highlight: View = itemView.findViewById(R.id.highlight)
    private val dateFormat: SimpleDateFormat = SimpleDateFormat(dateFormat, Locale.getDefault())
    private var transactionId: Long = -1

    fun bind(transaction: ScheduledTransaction,
             currencies: Dictionary<Int?, Currency>,
             accounts: Dictionary<Int?, String?>,
             receivers: Dictionary<Int?, String?>,
             categories: Dictionary<Int?, String?>,
             projects: Dictionary<Int?, String?>,
             hasSplits: Boolean) {
        transactionId = transaction.id.toLong()

        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = transaction.nextPayDate
        calendar.resetTime()
        val highLightCalendar = Calendar.getInstance(Locale.getDefault())
        highLightCalendar.resetTime()
        if (calendar < highLightCalendar)
            highlight.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.amountNegative))
        else if (calendar == highLightCalendar) {
            highlight.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.today))
        } else {
            highLightCalendar.add(Calendar.DATE, 2)
            if (calendar <= highLightCalendar)
                highlight.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.amountPositive))
            else
                highlight.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.transparent))
        }

        val once = transaction.type === ScheduleType.Once
        mIconTextView.setImageResource(if (once) R.drawable.ic_insert_invitation_black_24dp else R.drawable.ic_repeat_black_24dp)
        val year = transaction.nextPayDate.getDateYear()
        if (year != DateTimeHelper.year) {
            mYearTextView.text = year.toString()
            mYearTextView.visibility = View.VISIBLE
        } else {
            mYearTextView.visibility = View.GONE
        }
        mDateTextView.text = dateFormat.format(transaction.nextPayDate)
        mAmountTextView.text = currencies[transaction.accountId].amountToText(transaction.amount)
        if (transaction.amount < BigDecimal.ZERO) {
            mAmountTextView.setTextColor(ContextCompat.getColor(itemView.context, R.color.amountNegative))
        } else {
            mAmountTextView.setTextColor(ContextCompat.getColor(itemView.context, R.color.amountPositive))
        }
        mAccountTextView.text = accounts[transaction.accountId]
        if (transaction.receiverId != null) {
            mReceiverTextView.text = receivers[transaction.receiverId]
            mReceiverTextView.visibility = View.VISIBLE
        } else {
            mReceiverTextView.visibility = View.GONE
        }
        when {
            transaction.categoryId != null -> {
                mCategoryTextView.text = categories[transaction.categoryId]
                mCategoryTextView.visibility = View.VISIBLE
            }
            hasSplits -> {
                mCategoryTextView.setText(R.string.has_splits_text)
                mCategoryTextView.visibility = View.VISIBLE
            }
            else -> {
                mCategoryTextView.visibility = View.GONE
            }
        }
        when {
            transaction.projectId != null -> {
                mProjectTextView.text = projects[transaction.projectId]
                mProjectTextView.visibility = View.VISIBLE
            }
            hasSplits -> {
                mProjectTextView.setText(R.string.has_splits_text)
                mProjectTextView.visibility = View.VISIBLE
            }
            else -> {
                mProjectTextView.visibility = View.GONE
            }
        }
        var memo = transaction.memo?.trim { it <= ' ' }?.removeLineBreaks()
        if (!memo.isNullOrBlank()) {
            memo = MemoTemplatesHelper.processTemplates(itemView.context, memo,
                    transaction.nextPayDate)
            mMemoTextView.text = memo
            mMemoTextView.visibility = View.VISIBLE
        } else {
            mMemoTextView.visibility = View.GONE
        }
    }

    override fun onCreateContextMenu(menu: ContextMenu?, v: View?, menuInfo: ContextMenuInfo?) {
        val inflater = (itemView.context as Activity).menuInflater
        inflater.inflate(R.menu.context_menu_schedule_item, menu)
    }

    init {
        if (addMargins) {
            val lp = itemView.layoutParams as RecyclerView.LayoutParams
            val px = getPixels(8, itemView.context)
            lp.marginStart = px
            lp.marginEnd = px
        }
        if (clickListener != null) {
            itemView.setOnClickListener { clickListener.invoke(transactionId) }
        }
        if (addMargins) {
            itemView.setOnCreateContextMenuListener(this)
        }
    }
}
