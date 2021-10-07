package ru.alexeystarchikov.moneywallet.recyclerView

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.paging.*
import androidx.preference.PreferenceManager
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionTransferBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.createSelectionKey
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.util.*

class TransactionAdapter(
    private val context: Context,
    private val mDatabase: MoneyWalletDatabase,
    factory: DataSource.Factory<Int, Transaction>,
    private val clickListener: ((UUID) -> Unit)?,
    private val longClickListener: ((UUID, Int) -> Unit)?
) : PagingDataAdapter<Transaction, RecyclerView.ViewHolder>(object :
    DiffUtil.ItemCallback<Transaction>() {
    override fun areItemsTheSame(oldItem: Transaction, newItem: Transaction): Boolean {
        // User properties may have changed if reloaded from the DB, but ID is fixed
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Transaction, newItem: Transaction): Boolean {
        // NOTE: if you use equals, your object must properly override Object#equals()
        // Incorrectly returning false here will result in too many animations.
        return oldItem == newItem
    }
}) {
    private val mTransactionsDao: TransactionDao = mDatabase.transactionDao
    private val mCurrencies: Dictionary<UUID?, Currency> = Hashtable()
    private val preserveDecimals: Boolean = PreferencesHelper.getPreserveDecimals(context)
    private val dateFormat: String = PreferencesHelper.getTransactionDateFormat(context)
    private val mAccounts: Dictionary<UUID?, String?> = Hashtable()
    private val mAccounts1: Dictionary<UUID?, Boolean?> = Hashtable()
    private val mReceivers: Dictionary<UUID?, String?> = Hashtable()
    private val mCategories: Dictionary<UUID?, String?> = Hashtable()
    private val mProjects: Dictionary<UUID?, String?> = Hashtable()
    private val showTime: Boolean = PreferenceManager.getDefaultSharedPreferences(context)
        .getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
    private var tracker: SelectionTracker<String>? = null
    private var _transactionsPager: Pager<Int, Transaction>? = null
    val transactionsPager: Pager<Int, Transaction>
        get() = _transactionsPager!!

    fun setTracker(tracker: SelectionTracker<String>?) {
        this.tracker = tracker
    }

    private fun processCurrencyForAccount(accountId: UUID, db: MoneyWalletDatabase) {
        var currency = mCurrencies[accountId]
        if (currency == null) {
            currency = db.currencyDao.getForAccount(accountId)
            currency.setPreserveDecimals(preserveDecimals)
            mCurrencies.put(accountId, currency)
        }
    }

    private fun processAccount(accountId: UUID, db: MoneyWalletDatabase) {
        var accountName = mAccounts[accountId]
        if (accountName == null) {
            val account = db.accountDao[accountId]
            accountName = account?.name ?: "[Deleted $accountId]"
            mAccounts.put(accountId, accountName)
        }
        val flag = mAccounts1.get(accountId)
        if (flag == null) {
            val account = db.accountDao[accountId]
            mAccounts1.put(accountId, account?.isConsiderBalance ?: true)
        }
    }

    private fun processReceiver(receiverId: UUID, db: MoneyWalletDatabase) {
        var receiver = mReceivers[receiverId]
        if (receiver == null) {
            receiver = db.receiverDao[receiverId]?.name
            if (receiver != null)
                mReceivers.put(receiverId, receiver)
        }
    }

    private fun processCategory(categoryId: UUID, db: MoneyWalletDatabase) {
        var category = mCategories[categoryId]
        if (category == null) {
            category = db.categoryDao[categoryId]?.fullName
            if (category != null) {
                mCategories.put(categoryId, category)
            }
        }
    }

    private fun processProject(projectId: UUID, db: MoneyWalletDatabase) {
        var project = mProjects[projectId]
        if (project == null) {
            project = db.projectDao[projectId]?.fullName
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
            holder.bind(
                transaction,
                mCurrencies,
                mAccounts,
                mAccounts1,
                mReceivers,
                mCategories,
                mProjects,
                hasSplits,
                hasLocation,
                hasImages,
                tracker != null && tracker!!.isSelected(
                    createSelectionKey(
                        position,
                        transaction.id
                    )
                )
            )
        } else {
            (holder as TransferHolder).bind(
                transaction,
                otherTransaction,
                mDatabase,
                mCurrencies,
                mAccounts,
                mAccounts1,
                mProjects,
                hasLocation,
                hasImages,
                tracker != null && tracker!!.isSelected(
                    createSelectionKey(
                        position,
                        transaction.id
                    )
                )
            )
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layoutInflater = LayoutInflater.from(context)
        return if (viewType == 1) {
            TransferHolder(
                ListItemTransactionTransferBinding.inflate(
                    layoutInflater,
                    parent,
                    false
                ), dateFormat, showTime, clickListener, longClickListener
            )
        } else {
            TransactionHolder(
                ListItemTransactionBinding.inflate(layoutInflater, parent, false),
                dateFormat,
                showTime,
                clickListener,
                longClickListener
            )
        }
    }

    override fun getItemViewType(position: Int): Int {
        val transaction = getItem(position)
        return if (transaction?.otherTransactionId != null) {
            1
        } else 0
    }

    fun setDataSourceFactory(factory: DataSource.Factory<Int, Transaction>) {
        val config = PagingConfig(
            enablePlaceholders = true,
            prefetchDistance = 50,
            pageSize = 25,
            initialLoadSize = 50
        )
        _transactionsPager = Pager(config, pagingSourceFactory = factory.asPagingSourceFactory())
    }

    init {
        setDataSourceFactory(factory)
    }
}
