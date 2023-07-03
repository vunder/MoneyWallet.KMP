package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

class ScheduledTransactionHolder(
    inflater: LayoutInflater,
    parent: ViewGroup,
    addMargins: Boolean,
    dateFormat: String,
    clickListener: (UUID) -> Unit,
    contextMenuListener: ((ScheduledTransactionDetails) -> Unit)?
) : RecyclerView.ViewHolder(
    inflater.inflate(
        R.layout.list_item_scheduled_transaction,
        parent,
        false
    )
) {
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
    private lateinit var transaction: ScheduledTransactionDetails

    fun bind(transaction: ScheduledTransactionDetails) {
        this.transaction = transaction

        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.time = transaction.transaction.nextPayDate
        calendar.resetTime()
        val highLightCalendar = Calendar.getInstance(Locale.getDefault())
        highLightCalendar.resetTime()
        if (calendar < highLightCalendar)
            highlight.setBackgroundColor(
                ContextCompat.getColor(
                    itemView.context,
                    R.color.amountNegative
                )
            )
        else if (calendar == highLightCalendar) {
            highlight.setBackgroundColor(ContextCompat.getColor(itemView.context, R.color.today))
        } else {
            highLightCalendar.add(Calendar.DATE, 2)
            if (calendar <= highLightCalendar)
                highlight.setBackgroundColor(
                    ContextCompat.getColor(
                        itemView.context,
                        R.color.amountPositive
                    )
                )
            else
                highlight.setBackgroundColor(
                    ContextCompat.getColor(
                        itemView.context,
                        R.color.transparent
                    )
                )
        }

        val once = transaction.transaction.type === ScheduleType.Once
        mIconTextView.setImageResource(if (once) R.drawable.ic_insert_invitation_black_24dp else R.drawable.ic_repeat_black_24dp)
        val year = transaction.transaction.nextPayDate.getDateYear()
        if (year != DateTimeHelper.year) {
            mYearTextView.text = year.toString()
            mYearTextView.visibility = View.VISIBLE
        } else {
            mYearTextView.visibility = View.GONE
        }
        mDateTextView.text = dateFormat.format(transaction.transaction.nextPayDate)
        mAmountTextView.text = transaction.currency?.amountToText(transaction.transaction.amount)
        if (transaction.transaction.amount < BigDecimal.ZERO) {
            mAmountTextView.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    R.color.amountNegative
                )
            )
        } else {
            mAmountTextView.setTextColor(
                ContextCompat.getColor(
                    itemView.context,
                    R.color.amountPositive
                )
            )
        }
        mAccountTextView.text = transaction.account?.name
        if (transaction.receiver != null) {
            mReceiverTextView.text = transaction.receiver?.name
            mReceiverTextView.visibility = View.VISIBLE
        } else {
            mReceiverTextView.visibility = View.GONE
        }
        when {
            transaction.category != null -> {
                mCategoryTextView.text = transaction.category?.fullName
                mCategoryTextView.visibility = View.VISIBLE
            }

            transaction.hasSplits -> {
                mCategoryTextView.setText(R.string.has_splits_text)
                mCategoryTextView.visibility = View.VISIBLE
            }

            else -> {
                mCategoryTextView.visibility = View.GONE
            }
        }
        when {
            transaction.project != null -> {
                mProjectTextView.text = transaction.project?.fullName
                mProjectTextView.visibility = View.VISIBLE
            }

            transaction.hasSplits -> {
                mProjectTextView.setText(R.string.has_splits_text)
                mProjectTextView.visibility = View.VISIBLE
            }

            else -> {
                mProjectTextView.visibility = View.GONE
            }
        }
        var memo = transaction.transaction.memo?.trim { it <= ' ' }?.removeLineBreaks()
        if (!memo.isNullOrBlank()) {
            memo = MemoTemplatesHelper.processTemplates(
                itemView.context, memo,
                transaction.transaction.nextPayDate
            )
            mMemoTextView.text = memo
            mMemoTextView.visibility = View.VISIBLE
        } else {
            mMemoTextView.visibility = View.GONE
        }
    }

    init {
        if (addMargins) {
            val px = itemView.context.getPixels(8)
            (itemView.layoutParams as? RecyclerView.LayoutParams)?.let { lp ->
                lp.marginStart = px
                lp.marginEnd = px
            } ?: (itemView.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
                lp.marginStart = px
                lp.marginEnd = px
            }
        }
        itemView.setOnClickListener { clickListener(transaction.transaction.id) }
        if (addMargins && contextMenuListener != null)
            itemView.setOnCreateContextMenuListener { _, _, _ -> contextMenuListener(transaction) }
    }
}
