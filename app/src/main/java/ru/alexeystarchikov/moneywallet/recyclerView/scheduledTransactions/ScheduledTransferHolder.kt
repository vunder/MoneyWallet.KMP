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
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

class ScheduledTransferHolder(
        inflater: LayoutInflater,
        parent: ViewGroup,
        addMargins: Boolean,
        dateFormat: String,
        private val clickListener: ((Int) -> Unit)?
) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_scheduled_transfer, parent, false)), OnCreateContextMenuListener {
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
    private var transactionId: Int = -1

    fun bind(transaction: ScheduledTransaction,
             otherTransaction: ScheduledTransaction,
             currencies: Dictionary<Int?, Currency>,
             accounts: Dictionary<Int?, String?>,
             project: Project?) {
        transactionId = transaction.id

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
        mAmountTextView.text = currencies[transaction.accountId]
                .amountToText(transaction.amount)
        mAccountTextView.text = accounts[transaction.accountId]
        mDestTextView.text = String.format(
                itemView.context.getString(R.string.schedule_transfer_dest),
                accounts[if (transaction.amount < BigDecimal.ZERO) otherTransaction.accountId else transaction.accountId]
        )
        mSourceTextView.text = String.format(
                itemView.context.getString(R.string.schedule_transfer_source),
                accounts[if (transaction.amount < BigDecimal.ZERO) transaction.accountId else otherTransaction.accountId]
        )
        if (transaction.projectId != null) {
            mProjectTextView.text = project?.fullName
            mProjectTextView.visibility = View.VISIBLE
        } else {
            mProjectTextView.visibility = View.GONE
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
