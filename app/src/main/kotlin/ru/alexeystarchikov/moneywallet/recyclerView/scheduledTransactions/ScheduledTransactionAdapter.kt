package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.lang.ref.WeakReference
import java.math.BigDecimal
import java.util.*

class ScheduledTransactionAdapter(
        context: Context,
        database: MoneyWalletDatabase,
        private val clickListener: ((Long) -> Unit)?
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), StickyHeaderHandler {
    private val mDatabase: MoneyWalletDatabase = database
    private val mItems = ArrayList<ScheduleItem>()
    private var mMainCurrency: Currency? = null
    private val preserveDecimals: Boolean
    private val dateFormat: String
    private val mCurrencies = Hashtable<Int?, Currency>()
    private val mAccounts = Hashtable<Int?, String?>()
    private val mReceivers = Hashtable<Int?, String?>()
    private val mCategories = Hashtable<Int?, String?>()
    private val mProjects = Hashtable<Int?, String?>()
    private val context = WeakReference(context)
    private var showHeaders = false
    var position = 0

    private fun getTitle(transaction: ScheduledTransaction): String {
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
        if (transaction.nextPayDate.before(now)) return context.get()!!.getString(R.string.schedule_group_expired)
        if (transaction.nextPayDate.before(week)) return context.get()!!.getString(R.string.schedule_group_week)
        return if (transaction.nextPayDate.before(monthCalendar.time)) context.get()!!.getString(R.string.schedule_group_month) else context.get()!!.getString(R.string.schedule_group_later)
    }

    fun setItems(scheduledTransactions: List<ScheduledTransaction>) {
        setItems(scheduledTransactions, true)
    }

    fun setItems(scheduledTransactions: List<ScheduledTransaction>, createHeaders: Boolean) {
        showHeaders = createHeaders
        mMainCurrency = mDatabase.currencyDao.mainCurrency
        mMainCurrency!!.setPreserveDecimals(preserveDecimals)
        mItems.clear()
        var title = ""
        val scheduleDao = mDatabase.scheduledTransactionDao
        for (transaction in scheduledTransactions) {
            if (createHeaders) {
                val newTitle = getTitle(transaction)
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
                        val (id) = mDatabase.currencyDao.getForAccount(item.transaction.accountId)
                        val rate = mDatabase.currencyDao.getRate(id)
                        val r = rate?.rate ?: 1.0
                        header.Amount = header.Amount.add(item.transaction.amount.multiply(BigDecimal.valueOf(r)))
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
            currency = mDatabase.currencyDao.getForAccount(accountId)
            currency.setPreserveDecimals(preserveDecimals)
            mCurrencies[accountId] = currency
        }
    }

    private fun processAccount(accountId: Int) {
        var account = mAccounts[accountId]
        if (account == null) {
            account = mDatabase.accountDao[accountId]!!.name
            mAccounts[accountId] = account
        }
    }

    private fun processReceiver(receiverId: Int) {
        var receiver = mReceivers[receiverId]
        if (receiver == null) {
            receiver = mDatabase.receiverDao[receiverId]!!.name
            mReceivers[receiverId] = receiver
        }
    }

    private fun processCategory(categoryId: Int) {
        var category = mCategories[categoryId]
        if (category == null) {
            category = mDatabase.categoryDao[categoryId]!!.fullName
            mCategories[categoryId] = category ?: ""
        }
    }

    private fun processProject(projectId: Int) {
        var project = mProjects[projectId]
        if (project == null) {
            project = mDatabase.projectDao[projectId]!!.fullName
            mProjects[projectId] = project ?: ""
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = mItems[position]) {
            is ScheduleHeader -> (holder as ScheduledTransactionGroupHolder).bind(item, mMainCurrency!!)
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
                        hasSplits = mDatabase.scheduledTransactionDao.hasSplits(transaction.id)
                    }
                }
                if (transaction.projectId != null) {
                    processProject(transaction.projectId!!)
                }
                if (transaction.otherTransactionId == null) {
                    (holder as ScheduledTransactionHolder).bind(transaction,
                            mCurrencies, mAccounts, mReceivers, mCategories, mProjects, hasSplits)
                } else {
                    (holder as ScheduledTransferHolder).bind(transaction, otherTransaction!!,
                            mCurrencies, mAccounts, mProjects)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layoutInflater = LayoutInflater.from(context.get())
        val viewHolder: RecyclerView.ViewHolder
        viewHolder = when (viewType) {
            0 -> ScheduledTransactionGroupHolder(layoutInflater, parent)
            2 -> ScheduledTransferHolder(layoutInflater, parent, showHeaders, dateFormat, clickListener)
            else -> ScheduledTransactionHolder(layoutInflater, parent, showHeaders, dateFormat, clickListener)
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
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        preserveDecimals = PreferencesHelper.getPreserveDecimals(context)
        dateFormat = PreferencesHelper.getTransactionDateFormat(preferences)
    }
}
