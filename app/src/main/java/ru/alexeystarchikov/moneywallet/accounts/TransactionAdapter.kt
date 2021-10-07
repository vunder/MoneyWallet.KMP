package ru.alexeystarchikov.moneywallet.accounts

import android.content.Context
import android.os.Handler
import android.os.Looper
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
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.models.Currency
import java.lang.ref.WeakReference
import java.math.BigDecimal
import java.util.*
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalPagingApi::class)
class TransactionAdapter(
    context: Context,
    private val database: MoneyWalletDatabase,
    searchText: String?,
    filter: TransactionFilterModeEnum,
    private val clickListener: ((UUID) -> Unit)?,
    private val longClickListener: ((UUID, Int) -> Unit)?,
    private var account: Account
) : PagingDataAdapter<Transaction, RecyclerView.ViewHolder>(object :
    DiffUtil.ItemCallback<Transaction>() {
    override fun areItemsTheSame(oldUser: Transaction, newUser: Transaction): Boolean =
        // User properties may have changed if reloaded from the DB, but ID is fixed
        oldUser.id == newUser.id

    override fun areContentsTheSame(oldUser: Transaction, newUser: Transaction): Boolean =
        // NOTE: if you use equals, your object must properly override Object#equals()
        // Incorrectly returning false here will result in too many animations.
        oldUser == newUser
}) {
    private val mTransactionsDao: TransactionDao
    private val preserveDecimals: Boolean
    private val dateFormat: String
    private val mCurrencies: Dictionary<UUID?, Currency> = Hashtable()
    private val mAccounts: Dictionary<UUID?, Account> = Hashtable()
    private val mReceivers: Dictionary<UUID?, String?> = Hashtable()
    private val mCategories: Dictionary<UUID?, String?> = Hashtable()
    private val mProjects: Dictionary<UUID?, String?> = Hashtable()
    private val mBalanceList: MutableList<BalanceItem> = ArrayList()
    private var mNewList = true
    private val showTime: Boolean
    private var tracker: SelectionTracker<String>? = null
    private var waitingForData = false
    private var _refresh = false
    private var firstItemsToUpdate = 0
    private val hasSearch: Boolean
    private val hasFilter: Boolean
    private val contextWeakReference: WeakReference<Context?> = WeakReference(context)
    private var _transactionsPager: Pager<Int, Transaction>? = null
    val transactionsPager: Pager<Int, Transaction>
        get() = _transactionsPager!!

    fun setTracker(tracker: SelectionTracker<String>?) {
        this.tracker = tracker
    }

    suspend fun setPagedList(pagingData: PagingData<Transaction>) {
        _refresh = waitingForData && firstItemsToUpdate >= 0
        waitingForData = false
        this.submitData(pagingData)
    }

    fun loaded() {
        if (_refresh)
            notifyItemRangeChanged(0, firstItemsToUpdate)
        _refresh = false
    }

    fun waitForList(firstItemsToUpdate: Int) {
        waitingForData = true
        this.firstItemsToUpdate = firstItemsToUpdate
    }

    fun clearBalance() {
        mBalanceList.clear()
        refresh()
//        notifyDataSetChanged()
    }

    fun setAccount(value: Account) {
        account = value
    }

    private class BalanceItem(
        var Id: UUID = emptyGuid(),
        var Balance: BigDecimal? = BigDecimal.ZERO,
        var Amount: BigDecimal = BigDecimal.ZERO
    )

    private fun getBalance(db: MoneyWalletDatabase, position: Int, id: UUID): BigDecimal? {
        if (hasSearch || hasFilter || waitingForData) {
            mNewList = false
            return null
        }
        if (position == 0) {
            val transaction = getItem(position)
            if (transaction != null) {
                val balance = db.accountDao.getBalance(account.id)
                if (mBalanceList.size > 0) {
                    val balanceItem = mBalanceList[0]
                    if (balanceItem.Id != transaction.id) {
                        mBalanceList.add(
                            0,
                            BalanceItem(transaction.id, balance, transaction.amount)
                        )
                    } else if (balanceItem.Amount.compareTo(transaction.amount) != 0) {
                        //Updating balances
                        updateAmount(position, transaction.amount)
                    }
                } else {
                    mBalanceList.add(0, BalanceItem(transaction.id, balance, transaction.amount))
                }
            } else {
                mBalanceList.add(0, BalanceItem())
            }
        } else if (position == itemCount - 1) {
            insertToBottom(position)
        } else {
            //In the middle
            if (position < itemCount - 1) {
                if (position == mBalanceList.size && mNewList) {
                    insertToBottom(position)
                } else {
                    if (position >= mBalanceList.size) {
                        if (mBalanceList.isEmpty()) {
                            //Inserting first item with current account balance
                            val (id1, _, _, _, amount) = getItem(0) ?: return BigDecimal.ZERO
                            val balance = db.accountDao.getBalance(account.id)
                            mBalanceList.add(0, BalanceItem(id1, balance, amount))
                        }
                        for (i in mBalanceList.size - 1 until position) {
                            val (id1, _, _, _, amount) = getItem(i + 1) ?: return BigDecimal.ZERO
                            val b = mBalanceList[i]
                            mBalanceList.add(
                                BalanceItem(
                                    id1,
                                    b.Balance!!.subtract(b.Amount),
                                    amount
                                )
                            )
                        }
                    } else {
                        val transaction = getItem(position)
                        var balanceItem = mBalanceList[position]
                        if (transaction != null) {
                            if (transaction.id != balanceItem.Id) {
                                for (i in mBalanceList.indices) {
                                    val bi = mBalanceList[i]
                                    if (bi.Id == id) {
                                        if (i != position) {
                                            //Exchanging items
                                            mBalanceList.removeAt(i)
                                            mBalanceList.add(position, bi)
                                            //Updating balance between items
                                            val max =
                                                min(max(i, position) + 1, mBalanceList.size - 1)
                                            val min = min(i, position)
                                            var balance: BigDecimal?
                                            if (min > 0) {
                                                balance = mBalanceList[min - 1].Balance!!.subtract(
                                                    mBalanceList[min - 1].Amount
                                                )
                                            } else {
                                                balance = account.balance
                                                if (balance == null) {
                                                    balance =
                                                        database.accountDao.getBalance(account.id)
                                                    account.balance = balance
                                                }
                                            }
                                            for (j in min..max) {
                                                mBalanceList[j].Balance = balance
                                                balance = balance!!.subtract(mBalanceList[j].Amount)
                                            }
                                            Handler(Looper.getMainLooper()).postDelayed(
                                                { notifyItemRangeChanged(min, max - min) },
                                                100
                                            )
                                        }
                                        return bi.Balance
                                    }
                                }
                                //Adding new item with the value of the next item (values update following)
                                mBalanceList.add(
                                    position,
                                    BalanceItem(
                                        transaction.id,
                                        balanceItem.Balance,
                                        transaction.amount
                                    )
                                )
                                //Updating balance for the rest of items, including just added one
                                for (i in position downTo 0) {
                                    balanceItem = mBalanceList[i]
                                    balanceItem.Balance =
                                        balanceItem.Balance!!.add(transaction.amount)
                                }
                                Handler(Looper.getMainLooper()).postDelayed(
                                    { notifyItemRangeChanged(0, position + 1) },
                                    100
                                )
                            } else if (balanceItem.Amount.compareTo(transaction.amount) != 0) {
                                //Updating balances
                                updateAmount(position, transaction.amount)
                            }
                        }
                    }
                }
            }
        }
        if (mBalanceList.size == itemCount) {
            mNewList = false
        }
        return if (position < mBalanceList.size) mBalanceList[position].Balance else BigDecimal.ZERO
    }

    private fun insertToBottom(position: Int) {
        if (position >= mBalanceList.size) {
//            if (position > mBalanceList.size()) {
//                for (int i = mBalanceList.size() - 1; i < position; ++i) {
//                    Transaction transaction = getItem(i + 1);
//                    if (transaction == null)
//                        break;
//                    BalanceItem balanceItem = new BalanceItem(
//                            transaction.getId(),
//                            (i >= mBalanceList.size() ? BigDecimal.ZERO : mBalanceList.get(i).Balance).add(transaction.getAmount()),
//                            transaction.getAmount()
//                    );
//                    mBalanceList.add(balanceItem);
//                }
//            }
            val transaction = getItem(position)
            if (position == 0) {
                if (transaction != null)
                    mBalanceList.add(
                        BalanceItem(
                            transaction.id,
                            account.balance,
                            transaction.amount
                        )
                    )
                else
                    mBalanceList.add(BalanceItem())
            } else {
                if (position > mBalanceList.size) {
                    while (position > mBalanceList.size) {
                        val balanceItemPrev = mBalanceList.lastOrNull() ?: BalanceItem(
                            Amount = getItem(mBalanceList.size)?.amount ?: BigDecimal.ZERO,
                            Balance = account.balance ?: BigDecimal.ZERO
                        )
                        mBalanceList.add(
                            BalanceItem(
                                transaction!!.id,
                                balanceItemPrev.Balance!!.subtract(balanceItemPrev.Amount),
                                transaction.amount
                            )
                        )
                    }
                } else {
                    val balanceItemPrev = mBalanceList[position - 1]
                    if (transaction != null && transaction.id != balanceItemPrev.Id && position <= mBalanceList.size) {
                        if (mNewList) {
                            mBalanceList.add(
                                BalanceItem(
                                    transaction.id,
                                    balanceItemPrev.Balance!!.subtract(balanceItemPrev.Amount),
                                    transaction.amount
                                )
                            )
                        } else {
                            //Inserting new item to the bottom and updating all previous balance
                            mBalanceList.add(
                                BalanceItem(
                                    transaction.id,
                                    transaction.amount,
                                    transaction.amount
                                )
                            )
                            for (i in position - 1 downTo 0) {
                                val balanceItem = mBalanceList[i]
                                balanceItem.Balance = balanceItem.Balance!!.add(transaction.amount)
                            }
                            Handler(Looper.getMainLooper()).postDelayed(
                                { notifyItemRangeChanged(0, position + 1) },
                                100
                            )
                        }
                    } else {
                        mBalanceList.add(BalanceItem())
                    }
                }
            }
        } else {
            val transaction = getItem(position)
            if (transaction != null) {
                val balanceItem = mBalanceList[position]
                if (balanceItem.Id == transaction.id &&
                    balanceItem.Amount.compareTo(transaction.amount) != 0
                ) {
                    updateAmount(position, transaction.amount)
                }
            }
        }
    }

    fun itemDeleted(transaction: Transaction): Int {
        for (i in mBalanceList.indices) {
            var item = mBalanceList[i]
            if (item.Id == transaction.id) {
                mBalanceList.removeAt(i)
                for (j in i - 1 downTo 0) {
                    item = mBalanceList[j]
                    item.Balance = item.Balance!!.subtract(transaction.amount)
                }
                return i
            }
        }
        return -1
    }

    private fun updateAmount(position: Int, newAmount: BigDecimal) {
        //After editing amount updating balance of all transaction above the current
//        var balanceItem = mBalanceList[position]
//        val difference = newAmount.subtract(balanceItem.Amount)
//        balanceItem.Amount = newAmount
//        for (i in position - 1 downTo 0) {
//            balanceItem = mBalanceList[i]
//            balanceItem.Balance = balanceItem.Balance!!.add(difference)
//        }
//        if (position > 0) {
//            Handler(Looper.getMainLooper()).postDelayed(
//                    { notifyItemRangeChanged(0, position) },
//                    100)
//        }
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
        var account = mAccounts[accountId]
        if (account == null) {
            account = db.accountDao[accountId]
            mAccounts.put(
                accountId,
                account
                    ?: Account("[Deleted $accountId]", AccountType.Cash, mCurrencies[0])
            )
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
        val transaction = getItem(position)
        if (transaction == null || contextWeakReference.get() == null) return
        var otherTransaction: Transaction? = null
        var hasSplits = false
        val hasLocation = mTransactionsDao.hasLocation(transaction.id)
        val hasImages = mTransactionsDao.hasImages(transaction.id)
        processCurrencyForAccount(transaction.accountId, database)
        processAccount(transaction.accountId, database)
        if (transaction.otherTransactionId != null) {
            otherTransaction = mTransactionsDao[transaction.otherTransactionId!!]
            if (otherTransaction != null) {
                processCurrencyForAccount(otherTransaction.accountId, database)
                processAccount(otherTransaction.accountId, database)
                if (otherTransaction.projectId != null) {
                    processProject(otherTransaction.projectId!!, database)
                }
            }
        } else {
            if (transaction.receiverId != null) {
                processReceiver(transaction.receiverId!!, database)
            }
            if (transaction.categoryId != null) {
                processCategory(transaction.categoryId!!, database)
            } else {
                hasSplits = mTransactionsDao.hasSplits(transaction.id)
            }
        }
        if (transaction.projectId != null) {
            processProject(transaction.projectId!!, database)
        }
        if (holder is TransactionHolder) {
            holder.bind(
                transaction,
                getBalance(database, position, transaction.id),
                mCurrencies,
                mReceivers,
                mCategories,
                mProjects,
                hasSplits,
                hasLocation,
                hasImages,
                tracker != null && tracker!!.isSelected("$position ${transaction.id}")
            )
        } else {
            (holder as TransferHolder).bind(
                transaction,
                otherTransaction,
                getBalance(database, position, transaction.id),
                database,
                mCurrencies,
                mAccounts,
                mProjects,
                hasLocation,
                hasImages,
                tracker != null && tracker!!.isSelected("$position ${transaction.id}")
            )
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val layoutInflater = LayoutInflater.from(contextWeakReference.get())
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
        return if (transaction?.otherTransactionId != null) 1 else 0
    }

    init {
        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        preserveDecimals = PreferencesHelper.getPreserveDecimals(context)
        dateFormat = PreferencesHelper.getTransactionDateFormat(sharedPreferences)
        mTransactionsDao = database.transactionDao
        val config = PagingConfig(
            enablePlaceholders = true,
            prefetchDistance = 50,
            pageSize = 25,
            initialLoadSize = 50
        )
        hasSearch = !searchText.isNullOrBlank()
        hasFilter = filter != TransactionFilterModeEnum.None
        _transactionsPager = Pager(
            config,
            pagingSourceFactory = mTransactionsDao.getForAccount(
                this.account.id,
                searchText!!,
                filter
            ).asPagingSourceFactory(),
            remoteMediator = object : RemoteMediator<Int, Transaction>() {
                override suspend fun load(
                    loadType: LoadType,
                    state: PagingState<Int, Transaction>
                ): MediatorResult {
                    when (loadType) {
                        LoadType.REFRESH -> mBalanceList.clear()
                        LoadType.PREPEND -> {
                            for (i in mBalanceList.indices) {
                                val itemAtFront = state.firstItemOrNull()
                                if (mBalanceList[i].Id == itemAtFront?.id) {
                                    //Edited existing item
                                    var balance = this@TransactionAdapter.account.balance
                                    if (balance == null) {
                                        balance =
                                            database.accountDao.getBalance(this@TransactionAdapter.account.id)
                                        this@TransactionAdapter.account.balance = balance
                                    }
                                    val position = min(i + 1, mBalanceList.size - 1)
                                    for (j in 0..position) {
                                        mBalanceList[j].Balance = balance
                                        balance = balance!!.subtract(mBalanceList[j].Amount)
                                    }
                                    Handler(Looper.getMainLooper()).postDelayed(
                                        { notifyItemRangeChanged(0, position + 1) },
                                        100
                                    )
                                }
                            }
                        }
                        LoadType.APPEND -> {
                        }
                    }

                    return MediatorResult.Success(state.isEmpty())
                }
            })
        showTime = sharedPreferences.getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
    }
}
