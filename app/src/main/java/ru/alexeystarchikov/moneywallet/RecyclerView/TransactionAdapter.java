package ru.alexeystarchikov.moneywallet.RecyclerView;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Locale;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.paging.DataSource;
import androidx.paging.LivePagedListBuilder;
import androidx.paging.PagedList;
import androidx.paging.PagedListAdapter;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.AccountType;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionBinding;
import ru.alexeystarchikov.moneywallet.databinding.ListItemTransactionTransferBinding;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

import static androidx.core.content.ContextCompat.getColor;

public class TransactionAdapter extends PagedListAdapter<Transaction, RecyclerView.ViewHolder> {
    private Context context;
    private MoneyWalletDatabase mDatabase;
    private TransactionDao mTransactionsDao;
    private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
    private boolean preserveDecimals;
    private String dateFormat;
    private Dictionary<Integer, String> mAccounts = new Hashtable<>();
    private Dictionary<Integer, String> mReceivers = new Hashtable<>();
    private Dictionary<Integer, String> mCategories = new Hashtable<>();
    private Dictionary<Integer, String> mProjects = new Hashtable<>();
    private boolean showTime;
    private SelectionTracker<Long> tracker;
    private OnIdClickListener clickListener;
    private OnIdClickListener longClickListener;

    public final LiveData<PagedList<Transaction>> mTransactionsList;

    public TransactionAdapter(Context context, MoneyWalletDatabase database,
                              DataSource.Factory<Integer, Transaction> dataSourceFactory,
                              @Nullable OnIdClickListener clickListener,
                              @Nullable OnIdClickListener longClickListener) {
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

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        preserveDecimals = preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        dateFormat = PreferencesHelper.getTransactionDateFormat(preferences);
        this.context = context;
        mDatabase = database;
        mTransactionsDao = database.getTransactionDao();
        this.showTime = PreferenceManager.getDefaultSharedPreferences(context).getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false);

        PagedList.Config pagedListConfig =
                (new PagedList.Config.Builder())
                        .setEnablePlaceholders(true)
                        .setPrefetchDistance(50)
                        .setPageSize(50)
                        .setInitialLoadSizeHint(20)
                        .build();
        mTransactionsList = new LivePagedListBuilder<>(dataSourceFactory, pagedListConfig).build();

        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
        setHasStableIds(true);
    }

    public void setTracker(SelectionTracker<Long> tracker) {
        this.tracker = tracker;
    }

    private String getString(int id) {
        return context.getString(id);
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
        String accountName = mAccounts.get(accountId);
        if (accountName == null) {
            Account account = db.getAccountDao().get(accountId);
            accountName = account != null ? account.getName() : "[Deleted " + accountId + "]";
            mAccounts.put(accountId, accountName);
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
        if (transaction == null)
            return;

        Transaction otherTransaction = null;
        boolean hasSplits = false;
        boolean hasLocation = mTransactionsDao.hasLocation(transaction.getId());
        boolean hasImages = mTransactionsDao.hasImages(transaction.getId());
        processCurrencyForAccount(transaction.getAccountId(), mDatabase);
        processAccount(transaction.getAccountId(), mDatabase);
        if (transaction.getOtherTransactionId() != null) {
            otherTransaction = mTransactionsDao.get(transaction.getOtherTransactionId());
            if (otherTransaction != null) {
                processCurrencyForAccount(otherTransaction.getAccountId(), mDatabase);
                processAccount(otherTransaction.getAccountId(), mDatabase);
                if (otherTransaction.getProjectId() != null) {
                    processProject(otherTransaction.getProjectId(), mDatabase);
                }
            }
        } else {
            if (transaction.getReceiverId() != null) {
                processReceiver(transaction.getReceiverId(), mDatabase);
            }
            if (transaction.getCategoryId() != null) {
                processCategory(transaction.getCategoryId(), mDatabase);
            } else {
                hasSplits = mTransactionsDao.hasSplits(transaction.getId());
            }
        }
        if (transaction.getProjectId() != null) {
            processProject(transaction.getProjectId(), mDatabase);
        }
        if (holder instanceof TransactionHolder) {
            ((TransactionHolder) holder).bind(transaction, mCurrencies, mAccounts, mReceivers, mCategories,
                    mProjects, hasSplits, hasLocation, hasImages, tracker != null && tracker.isSelected((long) transaction.getId()));
        } else {
            ((TransferHolder) holder).bind(transaction, otherTransaction, mDatabase, mCurrencies, mAccounts,
                    mProjects, hasLocation, hasImages, tracker != null && tracker.isSelected((long) transaction.getId()));
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(context);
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
