package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.math.BigDecimal
import java.util.*

class ScheduledTransactionAdapter(
    private val database: MoneyWalletDatabase,
    private val mainCurrency: Currency,
    private val preserveDecimals: Boolean,
    private val dateFormat: String,
    private val clickListener: ((Int) -> Unit)?
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
    private val mItems = ArrayList<ScheduleItem>()
    private val mCurrencies = Hashtable<Int?, Currency>()
    private val mAccounts = Hashtable<Int?, String?>()
    private val mReceivers = Hashtable<Int?, String?>()
    private val mCategories = Hashtable<Int?, String?>()
    private val mProjects = Hashtable<Int?, String?>()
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

    fun setItems(scheduledTransactions: List<ScheduledTransaction>, context: Context) {
        setItems(scheduledTransactions, true, context)
    }

    fun setItems(
        scheduledTransactions: List<ScheduledTransaction>,
        createHeaders: Boolean,
        context: Context
    ) {
        showHeaders = createHeaders
        mItems.clear()
        var title = ""
        val scheduleDao = database.scheduledTransactionDao
        for (transaction in scheduledTransactions) {
            if (createHeaders) {
                val newTitle = getTitle(transaction, context)
                if (title.isEmpty() || title != newTitle) {
                    title = newTitle
                    val item: ScheduleItem = ScheduleHeader(newTitle, BigDecimal.valueOf(0))
                    mItems.add(item)
                }
            }
            val item = if (transaction.otherTransactionId == null) {
                ScheduleTransactionItem(transaction)
            } else {
                ScheduleTransferItem(transaction, scheduleDao[transaction.otherTransactionId!!]!!)
            }
            mItems.add(item)
        }
        if (createHeaders) {
            var header: ScheduleHeader? = null
            for (item in mItems) {
                when (item) {
                    is ScheduleHeader -> header = item
                    is ScheduleTransactionItem -> if (header != null) {
                        val (id) = database.currencyDao.getForAccount(item.transaction.accountId)
                        val rate = database.currencyRateDao.getRateForCurrency(id)
                        header.Amount = header.Amount.add(
                            item.transaction.amount.multiply(
                                BigDecimal.valueOf(rate)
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

    private fun processCurrencyForAccount(accountId: Int) {
        var currency = mCurrencies[accountId]
        if (currency == null) {
            currency = database.currencyDao.getForAccount(accountId)
            currency.setPreserveDecimals(preserveDecimals)
            mCurrencies[accountId] = currency
        }
    }

    private fun processAccount(accountId: Int) {
        var account = mAccounts[accountId]
        if (account == null) {
            account = database.accountDao[accountId]!!.name
            mAccounts[accountId] = account
        }
    }

    private fun processReceiver(receiverId: Int) {
        var receiver = mReceivers[receiverId]
        if (receiver == null) {
            receiver = database.receiverDao[receiverId]!!.name
            mReceivers[receiverId] = receiver
        }
    }

    private fun processCategory(categoryId: Int) {
        var category = mCategories[categoryId]
        if (category == null) {
            category = database.categoryDao[categoryId]!!.fullName
            mCategories[categoryId] = category ?: ""
        }
    }

    private fun processProject(projectId: Int) {
        var project = mProjects[projectId]
        if (project == null) {
            project = database.projectDao[projectId]!!.fullName
            mProjects[projectId] = project ?: ""
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = mItems[position]) {
            is ScheduleHeader -> (holder as ScheduledTransactionGroupHolder).bind(
                item,
                mainCurrency
            )
            is ScheduleTransactionItem -> {
                var hasSplits = false
                val transaction = item.transaction
                processCurrencyForAccount(transaction.accountId)
                processAccount(transaction.accountId)
                var otherTransaction: ScheduledTransaction? = null
                if (transaction.otherTransactionId != null) {
                    otherTransaction = (mItems[position] as ScheduleTransferItem).otherTransaction
                    processCurrencyForAccount(otherTransaction.accountId)
                    processAccount(otherTransaction.accountId)
                    if (otherTransaction.projectId != null) {
                        processProject(otherTransaction.projectId!!)
                    }
                } else {
                    if (transaction.receiverId != null) {
                        processReceiver(transaction.receiverId!!)
                    }
                    if (transaction.categoryId != null) {
                        processCategory(transaction.categoryId!!)
                    } else {
                        hasSplits = database.scheduledTransactionDao.hasSplits(transaction.id)
                    }
                }
                if (transaction.projectId != null) {
                    processProject(transaction.projectId!!)
                }
                if (transaction.otherTransactionId == null) {
                    (holder as ScheduledTransactionHolder).bind(
                        transaction,
                        mCurrencies, mAccounts, mReceivers, mCategories, mProjects, hasSplits
                    )
                } else {
                    (holder as ScheduledTransferHolder).bind(
                        transaction, otherTransaction!!,
                        mCurrencies, mAccounts, mProjects
                    )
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
                clickListener
            )
            else -> ScheduledTransactionHolder(
                layoutInflater,
                parent,
                showHeaders,
                dateFormat,
                clickListener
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

    init {
        mainCurrency.setPreserveDecimals(preserveDecimals)
        mCurrencies[mainCurrency.id] = mainCurrency
    }
}
