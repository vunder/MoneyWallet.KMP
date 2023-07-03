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

class ScheduledTransferHolder(
    inflater: LayoutInflater,
    parent: ViewGroup,
    addMargins: Boolean,
    dateFormat: String,
    clickListener: (UUID) -> Unit,
    contextMenuListener: ((ScheduledTransactionDetails) -> Unit)?
) : RecyclerView.ViewHolder(
    inflater.inflate(
        R.layout.list_item_scheduled_transfer,
        parent,
        false
    )
) {
    private val mYearTextView: TextView = itemView.findViewById(R.id.scheduled_transfer_date_year)
    private val mDateTextView: TextView = itemView.findViewById(R.id.scheduled_transfer_date)
    private val mIconTextView: ImageView = itemView.findViewById(R.id.scheduled_transfer_icon)
    private val mAmountTextView: TextView = itemView.findViewById(R.id.scheduled_transfer_amount)
    private val mAccountTextView: TextView = itemView.findViewById(R.id.scheduled_transfer_account)
    private val mDestTextView: TextView = itemView.findViewById(R.id.scheduled_transfer_dest)
    private val mSourceTextView: TextView = itemView.findViewById(R.id.scheduled_transfer_source)
    private val mProjectTextView: TextView = itemView.findViewById(R.id.scheduled_transfer_project)
    private val mMemoTextView: TextView = itemView.findViewById(R.id.scheduled_transfer_memo)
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
        mAccountTextView.text = transaction.account?.name
        mDestTextView.text = itemView.context.getString(
            R.string.schedule_transfer_dest,
            if (transaction.transaction.amount < BigDecimal.ZERO) transaction.otherAccount?.name else transaction.account?.name
        )
        mSourceTextView.text = itemView.context.getString(
            R.string.schedule_transfer_source,
            if (transaction.transaction.amount < BigDecimal.ZERO) transaction.account?.name else transaction.otherAccount?.name
        )
        if (transaction.project != null) {
            mProjectTextView.text = transaction.project?.fullName
            mProjectTextView.visibility = View.VISIBLE
        } else {
            mProjectTextView.visibility = View.GONE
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
