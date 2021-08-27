package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.math.BigDecimal
import java.util.*

class ScheduledTransactionAdapter(
    private val mainCurrency: Currency,
    private val dateFormat: String,
    private val clickListener: (Int) -> Unit,
    private val contextMenuListener: ((ScheduledTransactionDetails) -> Unit)? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
    private val mItems = ArrayList<ScheduleItem>()
    private var showHeaders = false
    var position = 0

    private fun getTitle(transaction: ScheduledTransaction, context: Context): String {
        val calendar = Calendar.getInstance(Locale.getDefault())
        calendar.resetTime()
        val now = calendar.time
        val dof = calendar[Calendar.DAY_OF_WEEK]
        val fdof = calendar.getActualMinimum(Calendar.DAY_OF_WEEK)
        var shift = 7 + (fdof - dof)
        shift += 1 //!!! because of weeks numbers
        while (shift > 7) {
            shift -= 7
        }
        calendar.add(Calendar.DATE, shift)
        val week = calendar.time
        calendar.add(Calendar.DATE, -shift)
        calendar.add(Calendar.MONTH, 1)
        val monthCalendar = Calendar.getInstance(Locale.getDefault())
        calendar.resetTime()
        monthCalendar[Calendar.YEAR] = calendar[Calendar.YEAR]
        monthCalendar[Calendar.MONTH] = calendar[Calendar.MONTH]
        monthCalendar[Calendar.DAY_OF_MONTH] = 1
        if (transaction.nextPayDate.before(now)) return context.getString(R.string.schedule_group_expired)
        if (transaction.nextPayDate.before(week)) return context.getString(R.string.schedule_group_week)
        return if (transaction.nextPayDate.before(monthCalendar.time)) context.getString(R.string.schedule_group_month) else context.getString(
            R.string.schedule_group_later
        )
    }

    fun setItems(scheduledTransactions: List<ScheduledTransactionDetails>, context: Context) {
        setItems(scheduledTransactions, true, context)
    }

    fun setItems(
        scheduledTransactions: List<ScheduledTransactionDetails>,
        createHeaders: Boolean,
        context: Context
    ) {
        showHeaders = createHeaders
        mItems.clear()
        var title = ""
        for (transaction in scheduledTransactions) {
            if (createHeaders) {
                val newTitle = getTitle(transaction.transaction, context)
                if (title.isEmpty() || title != newTitle) {
                    title = newTitle
                    val item: ScheduleItem = ScheduleHeader(newTitle, BigDecimal.valueOf(0))
                    mItems.add(item)
                }
            }
            val item = if (transaction.otherTransaction == null) {
                ScheduleTransactionItem(transaction)
            } else {
                ScheduleTransferItem(transaction)
            }
            mItems.add(item)
        }
        if (createHeaders) {
            var header: ScheduleHeader? = null
            for (item in mItems) {
                when (item) {
                    is ScheduleHeader -> header = item
                    is ScheduleTransactionItem -> if (header != null) {
                        header.Amount = header.Amount.add(
                            item.transaction.transaction.amount.multiply(
                                BigDecimal.valueOf(item.transaction.rate)
                            )
                        )
                    }
                }
            }
        }
        notifyDataSetChanged()
    }

    fun getItem(position: Int): ScheduleItem {
        return mItems[position]
    }

    override fun getItemCount(): Int {
        return mItems.size
    }

    override fun getItemViewType(position: Int): Int {
        val item = mItems[position]
        if (item.isHeader) return 0
        return if (item.javaClass == ScheduleTransferItem::class.java) 2 else 1
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = mItems[position]) {
            is ScheduleHeader -> (holder as ScheduledTransactionGroupHolder).bind(
                item,
                mainCurrency
            )
            is ScheduleTransactionItem -> {
                val transaction = item.transaction
                if (transaction.otherTransaction == null) {
                    (holder as ScheduledTransactionHolder).bind(transaction)
                } else {
                    (holder as ScheduledTransferHolder).bind(transaction)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layoutInflater = LayoutInflater.from(parent.context)
        val viewHolder: RecyclerView.ViewHolder = when (viewType) {
            0 -> ScheduledTransactionGroupHolder(layoutInflater, parent)
            2 -> ScheduledTransferHolder(
                layoutInflater,
                parent,
                showHeaders,
                dateFormat,
                clickListener,
                contextMenuListener
            )
            else -> ScheduledTransactionHolder(
                layoutInflater,
                parent,
                showHeaders,
                dateFormat,
                clickListener,
                contextMenuListener
            )
        }
        viewHolder.itemView.setOnLongClickListener {
            position = viewHolder.bindingAdapterPosition
            false
        }
        return viewHolder
    }

    override fun getAdapterData(): List<*> =
        mItems

}
