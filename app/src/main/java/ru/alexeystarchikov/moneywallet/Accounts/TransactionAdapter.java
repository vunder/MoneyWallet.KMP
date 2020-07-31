package ru.alexeystarchikov.moneywallet.Accounts;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.paging.LivePagedListBuilder;
import androidx.paging.PagedList;
import androidx.paging.PagedListAdapter;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import java.lang.ref.WeakReference;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.AccountType;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum;
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionBinding;
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionTransferBinding;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class TransactionAdapter extends PagedListAdapter<Transaction, RecyclerView.ViewHolder> {
    final LiveData<PagedList<Transaction>> transactionsList;
    private TransactionDao mTransactionsDao;
    private boolean preserveDecimals;
    private String dateFormat;
    private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
    private Dictionary<Integer, Account> mAccounts = new Hashtable<>();
    private Dictionary<Integer, String> mReceivers = new Hashtable<>();
    private Dictionary<Integer, String> mCategories = new Hashtable<>();
    private Dictionary<Integer, String> mProjects = new Hashtable<>();
    private List<BalanceItem> mBalanceList = new ArrayList<>();
    private boolean mNewList = true;
    private boolean showTime;
    private SelectionTracker<Long> tracker;
    private OnIdClickListener clickListener;
    private OnIdClickListener longClickListener;
    private MoneyWalletDatabase database;
    private boolean waitingForData = false;
    private int firstItemsToUpdate;
    private boolean hasSearch;
    private boolean hasFilter;
    private WeakReference<Context> contextWeakReference;
    private Account account;

    TransactionAdapter(Context context, MoneyWalletDatabase database, String searchText,
                       TransactionFilterModeEnum filter, OnIdClickListener clickListener,
                       OnIdClickListener longClickListener,
                       Account account) {
        super(new DiffUtil.ItemCallback<Transaction>() {
            @Override
            public boolean areItemsTheSame(@NonNull Transaction oldUser, @NonNull Transaction newUser) {
                // User properties may have changed if reloaded from the DB, but ID is fixed
                return oldUser.getId() == newUser.getId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull Transaction oldUser, @NonNull Transaction newUser) {
                // NOTE: if you use equals, your object must properly override Object#equals()
                // Incorrectly returning false here will result in too many animations.
                return oldUser.equals(newUser);
            }
        });

        contextWeakReference = new WeakReference<>(context);
        SharedPreferences sharedPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        preserveDecimals = sharedPreferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        dateFormat = PreferencesHelper.getTransactionDateFormat(sharedPreferences);
        this.database = database;
        mTransactionsDao = database.getTransactionDao();
        PagedList.Config pagedListConfig =
                (new PagedList.Config.Builder())
                        .setEnablePlaceholders(true)
                        .setPrefetchDistance(50)
                        .setPageSize(50)
                        .setInitialLoadSizeHint(20)
                        .build();
        hasSearch = !StringUtils.isEmpty(searchText);
        hasFilter = filter != TransactionFilterModeEnum.None;
        this.account = account;
        transactionsList = (new LivePagedListBuilder<>(mTransactionsDao.getForAccount(this.account.getId(), searchText, filter), pagedListConfig))
                .setBoundaryCallback(new PagedList.BoundaryCallback<Transaction>() {
                    @Override
                    public void onZeroItemsLoaded() {
                        mBalanceList.clear();
                        super.onZeroItemsLoaded();
                    }

                    @Override
                    public void onItemAtFrontLoaded(@NonNull Transaction itemAtFront) {
                        for (int i = 0; i < mBalanceList.size(); ++i) {
                            if (mBalanceList.get(i).Id == itemAtFront.getId()) {
                                //Edited existing item
                                BigDecimal balance = TransactionAdapter.this.account.getBalance();
                                if (balance == null) {
                                    balance = database.getAccountDao().getBalance(TransactionAdapter.this.account.getId());
                                    TransactionAdapter.this.account.setBalance(balance);
                                }
                                int position = Math.min(i + 1, mBalanceList.size() - 1);
                                for (int j = 0; j <= position; ++j) {
                                    mBalanceList.get(j).Balance = balance;
                                    balance = balance.subtract(mBalanceList.get(j).Amount);
                                }
                                new Handler().postDelayed(
                                        () -> notifyItemRangeChanged(0, position + 1),
                                        100);
                                break;
                            }
                        }
                        super.onItemAtFrontLoaded(itemAtFront);
                    }

                    @Override
                    public void onItemAtEndLoaded(@NonNull Transaction itemAtEnd) {
                        super.onItemAtEndLoaded(itemAtEnd);
                    }
                })
                .build();
        this.showTime = sharedPreferences.getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false);
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
        setHasStableIds(true);
    }

    void setTracker(SelectionTracker<Long> tracker) {
        this.tracker = tracker;
    }

    void setPagedList(PagedList<Transaction> pagedList) {
        boolean refresh = waitingForData && firstItemsToUpdate >= 0;
        waitingForData = false;
        this.submitList(pagedList, () -> {
            if (refresh) {
                notifyItemRangeChanged(0, firstItemsToUpdate);
            }
        });
    }

    void waitForList(int firstItemsToUpdate) {
        waitingForData = true;
        this.firstItemsToUpdate = firstItemsToUpdate;
    }

    void clearBalance() {
        mBalanceList.clear();
        notifyDataSetChanged();
    }

    void setAccount(Account value) {
        this.account = value;
    }

    private static class BalanceItem {
        int Id;
        BigDecimal Balance;
        BigDecimal Amount;

        BalanceItem() {
            this(0, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        BalanceItem(int id, BigDecimal balance, BigDecimal amount) {
            this.Id = id;
            this.Balance = balance;
            this.Amount = amount;
        }
    }

    private BigDecimal getBalance(MoneyWalletDatabase db, int position, int id) {
        if (hasSearch || hasFilter || waitingForData) {
            mNewList = false;
            return null;
        }
        if (position == 0) {
            Transaction transaction = getItem(position);
            if (transaction != null) {
                BigDecimal balance = db.getAccountDao().getBalance(account.getId());
                if (mBalanceList.size() > 0) {
                    BalanceItem balanceItem = mBalanceList.get(0);
                    if (balanceItem.Id != transaction.getId()) {
                        mBalanceList.add(0, new BalanceItem(transaction.getId(), balance, transaction.getAmount()));
                    } else if (balanceItem.Amount.compareTo(transaction.getAmount()) != 0) {
                        //Updating balances
                        updateAmount(position, transaction.getAmount());
                    }
                } else {
                    mBalanceList.add(0, new BalanceItem(transaction.getId(), balance, transaction.getAmount()));
                }
            } else {
                mBalanceList.add(0, new BalanceItem());
            }
        } else if (position == (getItemCount() - 1)) {
            insertToBottom(position);
        } else {
            //In the middle
            if (position < (getItemCount() - 1)) {
                if (position == mBalanceList.size() && mNewList) {
                    insertToBottom(position);
                } else {
                    if (position >= mBalanceList.size()) {
                        if (mBalanceList.isEmpty()) {
                            //Inserting first item with current account balance
                            Transaction t = getItem(0);
                            if (t == null) {
                                return BigDecimal.ZERO;
                            }
                            BigDecimal balance = db.getAccountDao().getBalance(account.getId());
                            mBalanceList.add(0, new BalanceItem(t.getId(), balance, t.getAmount()));
                        }
                        for (int i = mBalanceList.size() - 1; i < position; ++i) {
                            Transaction t = getItem(i + 1);
                            if (t == null) {
                                return BigDecimal.ZERO;
                            }
                            BalanceItem b = mBalanceList.get(i);
                            mBalanceList.add(new BalanceItem(t.getId(), b.Balance.subtract(b.Amount), t.getAmount()));
                        }
                    } else {
                        Transaction transaction = getItem(position);
                        BalanceItem balanceItem = mBalanceList.get(position);
                        if (transaction != null) {
                            if (transaction.getId() != balanceItem.Id) {
                                for (int i = 0; i < mBalanceList.size(); ++i) {
                                    BalanceItem bi = mBalanceList.get(i);
                                    if (bi.Id == id) {
                                        if (i != position) {
                                            //Exchanging items
                                            mBalanceList.remove(i);
                                            mBalanceList.add(position, bi);
                                            //Updating balance between items
                                            int max = Math.min(Math.max(i, position) + 1, mBalanceList.size() - 1);
                                            int min = Math.min(i, position);
                                            BigDecimal balance;
                                            if (min > 0) {
                                                balance = mBalanceList.get(min - 1).Balance.subtract(mBalanceList.get(min - 1).Amount);
                                            } else {
                                                balance = account.getBalance();
                                                if (balance == null) {
                                                    balance = database.getAccountDao().getBalance(account.getId());
                                                    account.setBalance(balance);
                                                }
                                            }
                                            for (int j = min; j <= max; ++j) {
                                                mBalanceList.get(j).Balance = balance;
                                                balance = balance.subtract(mBalanceList.get(j).Amount);
                                            }
                                            new Handler().postDelayed(
                                                    () -> notifyItemRangeChanged(min, max - min),
                                                    100);
                                        }
                                        return bi.Balance;
                                    }
                                }
                                //Adding new item with the value of the next item (values update following)
                                mBalanceList.add(
                                        position,
                                        new BalanceItem(
                                                transaction.getId(),
                                                balanceItem.Balance,
                                                transaction.getAmount()));
                                //Updating balance for the rest of items, including just added one
                                for (int i = position; i >= 0; --i) {
                                    balanceItem = mBalanceList.get(i);
                                    balanceItem.Balance = balanceItem.Balance
                                            .add(transaction.getAmount());
                                }
                                new Handler().postDelayed(
                                        () -> notifyItemRangeChanged(0, position + 1),
                                        100);
                            } else if (balanceItem.Amount.compareTo(transaction.getAmount()) != 0) {
                                //Updating balances
                                updateAmount(position, transaction.getAmount());
                            }
                        }
                    }
                }
            }
        }
        if (mBalanceList.size() == getItemCount()) {
            mNewList = false;
        }
        return position < mBalanceList.size()
                ? mBalanceList.get(position).Balance
                : BigDecimal.ZERO;
    }

    private void insertToBottom(int position) {
        if (position >= mBalanceList.size()) {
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
            Transaction transaction = getItem(position);
            BalanceItem balanceItemPrev = mBalanceList.get(position - 1);
            if (transaction != null &&
                    transaction.getId() != balanceItemPrev.Id &&
                    position <= mBalanceList.size()) {
                if (mNewList) {
                    mBalanceList.add(
                            new BalanceItem(
                                    transaction.getId(),
                                    balanceItemPrev.Balance.subtract(balanceItemPrev.Amount),
                                    transaction.getAmount()));
                } else {
                    //Inserting new item to the bottom and updating all previous balance
                    mBalanceList.add(
                            new BalanceItem(
                                    transaction.getId(),
                                    transaction.getAmount(),
                                    transaction.getAmount()));
                    for (int i = position - 1; i >= 0; --i) {
                        BalanceItem balanceItem = mBalanceList.get(i);
                        balanceItem.Balance = balanceItem.Balance
                                .add(transaction.getAmount());
                    }
                    new Handler().postDelayed(
                            () -> notifyItemRangeChanged(0, position + 1),
                            100);
                }
            } else {
                mBalanceList.add(new BalanceItem());
            }
        } else {
            Transaction transaction = getItem(position);
            if (transaction != null) {
                BalanceItem balanceItem = mBalanceList.get(position);
                if (balanceItem.Id == transaction.getId() &&
                        balanceItem.Amount.compareTo(transaction.getAmount()) != 0) {
                    updateAmount(position, transaction.getAmount());
                }
            }
        }
    }

    int itemDeleted(Transaction transaction) {
        for (int i = 0; i < mBalanceList.size(); ++i) {
            BalanceItem item = mBalanceList.get(i);
            if (item.Id == transaction.getId()) {
                mBalanceList.remove(i);
                for (int j = i - 1; j >= 0; --j) {
                    item = mBalanceList.get(j);
                    item.Balance = item.Balance.subtract(transaction.getAmount());
                }
                return i;
            }
        }
        return -1;
    }

    private void updateAmount(int position, BigDecimal newAmount) {
        //After editing amount updating balance of all transaction above the current
        BalanceItem balanceItem = mBalanceList.get(position);
        BigDecimal difference = newAmount.subtract(balanceItem.Amount);
        balanceItem.Amount = newAmount;
        for (int i = position; i >= 0; --i) {
            balanceItem = mBalanceList.get(i);
            balanceItem.Balance = balanceItem.Balance
                    .add(difference);
        }
        if (position > 0) {
            new Handler().postDelayed(
                    () -> notifyItemRangeChanged(0, position),
                    100);
        }
    }

    private void processCurrencyForAccount(int accountId, MoneyWalletDatabase db) {
        Currency currency = mCurrencies.get(accountId);
        if (currency == null) {
            currency = db.getCurrencyDao().getForAccount(accountId);
            currency.setPreserveDecimals(preserveDecimals);
            mCurrencies.put(accountId, currency);
        }
    }

    private void processAccount(int accountId, MoneyWalletDatabase db) {
        Account account = mAccounts.get(accountId);
        if (account == null) {
            account = db.getAccountDao().get(accountId);
            mAccounts.put(
                    accountId,
                    account != null
                            ? account
                            : new Account("[Deleted " + accountId + "]", AccountType.Cash, mCurrencies.get(0))
            );
        }
    }

    private void processReceiver(int receiverId, MoneyWalletDatabase db) {
        String receiver = mReceivers.get(receiverId);
        if (receiver == null) {
            receiver = db.getReceiverDao().get(receiverId).getName();
            mReceivers.put(receiverId, receiver);
        }
    }

    private void processCategory(int categoryId, MoneyWalletDatabase db) {
        String category = mCategories.get(categoryId);
        if (category == null) {
            category = db.getCategoryDao().get(categoryId).getFullName();
            if (category != null) {
                mCategories.put(categoryId, category);
            }
        }
    }

    private void processProject(int projectId, MoneyWalletDatabase db) {
        String project = mProjects.get(projectId);
        if (project == null) {
            project = db.getProjectDao().get(projectId).getFullName();
            if (project != null) {
                mProjects.put(projectId, project);
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, final int position) {
        Transaction transaction = getItem(position);
        if (transaction == null || contextWeakReference.get() == null)
            return;

        Transaction otherTransaction = null;
        boolean hasSplits = false;
        boolean hasLocation = mTransactionsDao.hasLocation(transaction.getId());
        boolean hasImages = mTransactionsDao.hasImages(transaction.getId());
        processCurrencyForAccount(transaction.getAccountId(), database);
        processAccount(transaction.getAccountId(), database);
        if (transaction.getOtherTransactionId() != null) {
            otherTransaction = mTransactionsDao.get(transaction.getOtherTransactionId());
            if (otherTransaction != null) {
                processCurrencyForAccount(otherTransaction.getAccountId(), database);
                processAccount(otherTransaction.getAccountId(), database);
                if (otherTransaction.getProjectId() != null) {
                    processProject(otherTransaction.getProjectId(), database);
                }
            }
        } else {
            if (transaction.getReceiverId() != null) {
                processReceiver(transaction.getReceiverId(), database);
            }
            if (transaction.getCategoryId() != null) {
                processCategory(transaction.getCategoryId(), database);
            } else {
                hasSplits = mTransactionsDao.hasSplits(transaction.getId());
            }
        }
        if (transaction.getProjectId() != null) {
            processProject(transaction.getProjectId(), database);
        }
        if (holder instanceof TransactionHolder) {
            ((TransactionHolder) holder).bind(transaction, getBalance(database, position, transaction.getId()), mCurrencies,
                    mReceivers, mCategories, mProjects, hasSplits, hasLocation, hasImages, tracker != null && tracker.isSelected((long) transaction.getId()));
        } else {
            ((TransferHolder) holder).bind(transaction, otherTransaction, getBalance(database, position, transaction.getId()),
                    database, mCurrencies, mAccounts, mProjects, hasLocation, hasImages, tracker != null && tracker.isSelected((long) transaction.getId()));
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(contextWeakReference.get());
        RecyclerView.ViewHolder viewHolder;
        if (viewType == 1) {
            viewHolder = new TransferHolder(ListItemTransactionTransferBinding.inflate(layoutInflater, parent, false), dateFormat, showTime, clickListener, longClickListener);
        } else {
            viewHolder = new TransactionHolder(ListItemTransactionBinding.inflate(layoutInflater, parent, false), dateFormat, showTime, clickListener, longClickListener);
        }
        return viewHolder;
    }

    @Override
    public int getItemViewType(int position) {
        Transaction transaction = getItem(position);
        if (transaction != null && transaction.getOtherTransactionId() != null) {
            return 1;
        }
        return 0;
    }

    @Override
    public long getItemId(int position) {
        if (position >= this.getItemCount())
            return -1;
        Transaction transaction = getItem(position);
        return transaction != null ? transaction.getId() : -1;
    }
}
