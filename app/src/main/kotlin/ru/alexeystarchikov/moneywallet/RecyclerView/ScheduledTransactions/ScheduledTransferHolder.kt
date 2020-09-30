package ru.alexeystarchikov.moneywallet.RecyclerView.ScheduledTransactions

import android.app.Activity
import android.util.TypedValue
import android.view.ContextMenu
import android.view.ContextMenu.ContextMenuInfo
import android.view.LayoutInflater
import android.view.View
import android.view.View.OnCreateContextMenuListener
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper.getYear
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

class ScheduledTransferHolder internal constructor(inflater: LayoutInflater, parent: ViewGroup, addMargins: Boolean,
                                                   dateFormat: String, clickListener: OnIdClickListener?) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_scheduled_transfer, parent, false)), OnCreateContextMenuListener {
    private var mTransaction: ScheduledTransaction? = null
    private val mYearTextView: TextView
    private val mDateTextView: TextView
    private val mIconTextView: ImageView
    private val mAmountTextView: TextView
    private val mAccountTextView: TextView
    private val mDestTextView: TextView
    private val mSourceTextView: TextView
    private val mProjectTextView: TextView
    private val mMemoTextView: TextView
    private val dateFormat: SimpleDateFormat
    fun bind(transaction: ScheduledTransaction?,
             otherTransaction: ScheduledTransaction,
             currencies: Dictionary<Int?, Currency>,
             accounts: Dictionary<Int?, String?>,
             projects: Dictionary<Int?, String?>) {
        mTransaction = transaction
        val once = mTransaction!!.type === ScheduleType.Once
        mIconTextView.setImageResource(if (once) R.drawable.ic_insert_invitation_black_24dp else R.drawable.ic_repeat_black_24dp
        )
        val year = getYear(mTransaction!!.nextPayDate)
        if (year != DateTimeHelper.year) {
            mYearTextView.text = year.toString()
            mYearTextView.visibility = View.VISIBLE
        } else {
            mYearTextView.visibility = View.GONE
        }
        mDateTextView.text = dateFormat.format(mTransaction!!.nextPayDate)
        mAmountTextView.text = currencies[mTransaction!!.accountId]
                .amountToText(mTransaction!!.amount)
        mAccountTextView.text = accounts[mTransaction!!.accountId]
        mDestTextView.text = String.format(
                itemView.context.getString(R.string.schedule_transfer_dest),
                accounts[if (mTransaction!!.amount < BigDecimal.ZERO) otherTransaction.accountId else mTransaction!!.accountId]
        )
        mSourceTextView.text = String.format(
                itemView.context.getString(R.string.schedule_transfer_source),
                accounts[if (mTransaction!!.amount < BigDecimal.ZERO) mTransaction!!.accountId else otherTransaction.accountId]
        )
        if (mTransaction!!.projectId != null) {
            mProjectTextView.text = projects[mTransaction!!.projectId]
            mProjectTextView.visibility = View.VISIBLE
        } else {
            mProjectTextView.visibility = View.GONE
        }
        var memo = if (mTransaction!!.memo != null) mTransaction!!.memo!!.trim { it <= ' ' }.replace("\r", "\r\n").replace("\r\n\n", "\r\n") else ""
        if (memo.isNotEmpty()) {
            memo = MemoTemplatesHelper.processTemplates(itemView.context, memo,
                    mTransaction!!.nextPayDate)
            mMemoTextView.text = memo
            mMemoTextView.visibility = View.VISIBLE
        } else {
            mMemoTextView.visibility = View.GONE
        }
    }

    override fun onCreateContextMenu(contextMenu: ContextMenu, view: View,
                                     contextMenuInfo: ContextMenuInfo) {
        val inflater = (itemView.context as Activity).menuInflater
        inflater.inflate(R.menu.context_menu_schedule_item, contextMenu)
    }

    init {
        if (addMargins) {
            val lp = itemView.layoutParams as RecyclerView.LayoutParams
            val r = itemView.context.resources
            val px = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, 8f,
                    r.displayMetrics
            ).toInt()
            lp.marginStart = px
            lp.marginEnd = px
        }
        if (clickListener != null) {
            itemView.setOnClickListener { clickListener.onClick(mTransaction!!.id.toLong()) }
        }
        if (addMargins) {
            itemView.setOnCreateContextMenuListener(this)
        }
        mIconTextView = itemView.findViewById(R.id.scheduled_transfer_icon)
        mYearTextView = itemView.findViewById(R.id.scheduled_transfer_date_year)
        mDateTextView = itemView.findViewById(R.id.scheduled_transfer_date)
        mAmountTextView = itemView.findViewById(R.id.scheduled_transfer_amount)
        mAccountTextView = itemView.findViewById(R.id.scheduled_transfer_account)
        mDestTextView = itemView.findViewById(R.id.scheduled_transfer_dest)
        mSourceTextView = itemView.findViewById(R.id.scheduled_transfer_source)
        mProjectTextView = itemView.findViewById(R.id.scheduled_transfer_project)
        mMemoTextView = itemView.findViewById(R.id.scheduled_transfer_memo)
        this.dateFormat = SimpleDateFormat(dateFormat, Locale.getDefault())
    }
}