package ru.alexeystarchikov.moneywallet.recyclerView

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.lifecycle.LiveData
import androidx.paging.DataSource
import androidx.paging.LivePagedListBuilder
import androidx.paging.PagedList
import androidx.paging.PagedListAdapter
import androidx.preference.PreferenceManager
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionTransferBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.util.*

class TransactionAdapter(
        private val context: Context,
        private val mDatabase: MoneyWalletDatabase,
        dataSourceFactory: DataSource.Factory<Int, Transaction>,
        private val clickListener: ((Long) -> Unit)?,
        private val longClickListener: ((Long) -> Unit)?
) : PagedListAdapter<Transaction, RecyclerView.ViewHolder>(object : DiffUtil.ItemCallback<Transaction>() {
    override fun areItemsTheSame(oldUser: Transaction, newUser: Transaction): Boolean {
        // User properties may have changed if reloaded from the DB, but ID is fixed
        return oldUser.id == newUser.id
    }

    override fun areContentsTheSame(oldUser: Transaction, newUser: Transaction): Boolean {
        // NOTE: if you use equals, your object must properly override Object#equals()
        // Incorrectly returning false here will result in too many animations.
        return oldUser == newUser
    }
}) {
    private val mTransactionsDao: TransactionDao = mDatabase.transactionDao
    private val mCurrencies: Dictionary<Int?, Currency> = Hashtable()
    private val preserveDecimals: Boolean
    private val dateFormat: String
    private val mAccounts: Dictionary<Int?, String?> = Hashtable()
    private val mReceivers: Dictionary<Int?, String?> = Hashtable()
    private val mCategories: Dictionary<Int?, String?> = Hashtable()
    private val mProjects: Dictionary<Int?, String?> = Hashtable()
    private val showTime: Boolean
    private var tracker: SelectionTracker<Long>? = null
    private var _mTransactionsList: LiveData<PagedList<Transaction>>? = null
    val mTransactionsList: LiveData<PagedList<Transaction>> get() = _mTransactionsList!!

    fun setTracker(tracker: SelectionTracker<Long>?) {
        this.tracker = tracker
    }

    private fun processCurrencyForAccount(accountId: Int, db: MoneyWalletDatabase) {
        var currency = mCurrencies[accountId]
        if (currency == null) {
            currency = db.currencyDao.getForAccount(accountId)
            currency.setPreserveDecimals(preserveDecimals)
            mCurrencies.put(accountId, currency)
        }
    }

    private fun processAccount(accountId: Int, db: MoneyWalletDatabase) {
        var accountName = mAccounts[accountId]
        if (accountName == null) {
            val account = db.accountDao[accountId]
            accountName = account?.name ?: "[Deleted $accountId]"
            mAccounts.put(accountId, accountName)
        }
    }

    private fun processReceiver(receiverId: Int, db: MoneyWalletDatabase) {
        var receiver = mReceivers[receiverId]
        if (receiver == null) {
            receiver = db.receiverDao[receiverId]!!.name
            mReceivers.put(receiverId, receiver)
        }
    }

    private fun processCategory(categoryId: Int, db: MoneyWalletDatabase) {
        var category = mCategories[categoryId]
        if (category == null) {
            category = db.categoryDao[categoryId]!!.fullName
            if (category != null) {
                mCategories.put(categoryId, category)
            }
        }
    }

    private fun processProject(projectId: Int, db: MoneyWalletDatabase) {
        var project = mProjects[projectId]
        if (project == null) {
            project = db.projectDao[projectId]!!.fullName
            if (project != null) {
                mProjects.put(projectId, project)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val transaction = getItem(position) ?: return
        var otherTransaction: Transaction? = null
        var hasSplits = false
        val hasLocation = mTransactionsDao.hasLocation(transaction.id)
        val hasImages = mTransactionsDao.hasImages(transaction.id)
        processCurrencyForAccount(transaction.accountId, mDatabase)
        processAccount(transaction.accountId, mDatabase)
        if (transaction.otherTransactionId != null) {
            otherTransaction = mTransactionsDao[transaction.otherTransactionId!!]
            if (otherTransaction != null) {
                processCurrencyForAccount(otherTransaction.accountId, mDatabase)
                processAccount(otherTransaction.accountId, mDatabase)
                if (otherTransaction.projectId != null) {
                    processProject(otherTransaction.projectId!!, mDatabase)
                }
            }
        } else {
            if (transaction.receiverId != null) {
                processReceiver(transaction.receiverId!!, mDatabase)
            }
            if (transaction.categoryId != null) {
                processCategory(transaction.categoryId!!, mDatabase)
            } else {
                hasSplits = mTransactionsDao.hasSplits(transaction.id)
            }
        }
        if (transaction.projectId != null) {
            processProject(transaction.projectId!!, mDatabase)
        }
        if (holder is TransactionHolder) {
            holder.bind(transaction, mCurrencies, mAccounts, mReceivers, mCategories,
                    mProjects, hasSplits, hasLocation, hasImages, tracker != null && tracker!!.isSelected(transaction.id.toLong()))
        } else {
            (holder as TransferHolder).bind(transaction, otherTransaction, mDatabase, mCurrencies, mAccounts,
                    mProjects, hasLocation, hasImages, tracker != null && tracker!!.isSelected(transaction.id.toLong()))
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layoutInflater = LayoutInflater.from(context)
        val viewHolder: RecyclerView.ViewHolder
        viewHolder = if (viewType == 1) {
            TransferHolder(ListItemTransactionTransferBinding.inflate(layoutInflater, parent, false), dateFormat, showTime, clickListener, longClickListener)
        } else {
            TransactionHolder(ListItemTransactionBinding.inflate(layoutInflater, parent, false), dateFormat, showTime, clickListener, longClickListener)
        }
        return viewHolder
    }

    override fun getItemViewType(position: Int): Int {
        val transaction = getItem(position)
        return if (transaction?.otherTransactionId != null) {
            1
        } else 0
    }

    override fun getItemId(position: Int): Long {
        if (position >= this.itemCount) return -1
        val transaction = getItem(position)
        return transaction?.id?.toLong() ?: -1
    }

    fun setDataSourceFactory(dataSourceFactory: DataSource.Factory<Int, Transaction>) {
        val pagedListConfig = PagedList.Config.Builder()
                .setEnablePlaceholders(true)
                .setPrefetchDistance(50)
                .setPageSize(50)
                .setInitialLoadSizeHint(20)
                .build()
        _mTransactionsList = LivePagedListBuilder(dataSourceFactory, pagedListConfig).build()
    }

    init {
        val preferences = PreferenceManager.getDefaultSharedPreferences(context)
        preserveDecimals = PreferencesHelper.getPreserveDecimals(context)
        dateFormat = PreferencesHelper.getTransactionDateFormat(preferences)
        showTime = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
        setDataSourceFactory(dataSourceFactory)
        setHasStableIds(true)
    }
}
