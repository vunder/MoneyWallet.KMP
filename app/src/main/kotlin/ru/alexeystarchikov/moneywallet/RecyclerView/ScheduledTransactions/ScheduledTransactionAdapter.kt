package ru.alexeystarchikov.moneywallet.RecyclerView.ScheduledTransactions;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;

import java.lang.ref.WeakReference;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.ScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.CurrencyRate;
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class ScheduledTransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> implements StickyHeaderHandler {
    private MoneyWalletDatabase mDatabase;
    private List<ScheduleItem> mItems = new ArrayList<>();
    private Currency mMainCurrency;
    private boolean preserveDecimals;
    private String dateFormat;
    private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
    private Dictionary<Integer, String> mAccounts = new Hashtable<>();
    private Dictionary<Integer, String> mReceivers = new Hashtable<>();
    private Dictionary<Integer, String> mCategories = new Hashtable<>();
    private Dictionary<Integer, String> mProjects = new Hashtable<>();
    private WeakReference<Context> context;
    private boolean showHeaders = false;
    private OnIdClickListener clickListener;

    private int mPosition;

    public int getPosition() {
        return mPosition;
    }

    public void setPosition(int value) {
        mPosition = value;
    }

    private String getTitle(ScheduledTransaction transaction) {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        DateTimeHelper.resetTime(calendar);
        Date now = calendar.getTime();
        int dof = calendar.get(Calendar.DAY_OF_WEEK);
        int fdof = calendar.getActualMinimum(Calendar.DAY_OF_WEEK);
        int shift = 7 + (fdof - dof);
        shift += 1;//!!! because of weeks numbers
        while (shift > 7) {
            shift -= 7;
        }
        calendar.add(Calendar.DATE, shift);
        Date week = calendar.getTime();
        calendar.add(Calendar.DATE, -shift);
        calendar.add(Calendar.MONTH, 1);
        Calendar monthCalendar = Calendar.getInstance(Locale.getDefault());
        DateTimeHelper.resetTime(calendar);
        monthCalendar.set(Calendar.YEAR, calendar.get(Calendar.YEAR));
        monthCalendar.set(Calendar.MONTH, calendar.get(Calendar.MONTH));
        monthCalendar.set(Calendar.DAY_OF_MONTH, 1);

        if (transaction.getNextPayDate().before(now))
            return context.get().getString(R.string.schedule_group_expired);
        if (transaction.getNextPayDate().before(week))
            return context.get().getString(R.string.schedule_group_week);
        if (transaction.getNextPayDate().before(monthCalendar.getTime()))
            return context.get().getString(R.string.schedule_group_month);
        return context.get().getString(R.string.schedule_group_later);
    }

    public ScheduledTransactionAdapter(Context context, MoneyWalletDatabase database, @Nullable OnIdClickListener clickListener) {
        this.context = new WeakReference<>(context);
        mDatabase = database;
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
        preserveDecimals = preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        dateFormat = PreferencesHelper.getTransactionDateFormat(preferences);
        this.clickListener = clickListener;
    }

    public void setItems(List<ScheduledTransaction> scheduledTransactions) {
        setItems(scheduledTransactions, true);
    }

    public void setItems(List<ScheduledTransaction> scheduledTransactions, boolean createHeaders) {
        this.showHeaders = createHeaders;
        mMainCurrency = mDatabase.getCurrencyDao().getMainCurrency();
        mMainCurrency.setPreserveDecimals(preserveDecimals);
        mItems.clear();
        String title = "";
        ScheduledTransactionDao scheduleDao = mDatabase.getScheduledTransactionDao();
        for (ScheduledTransaction transaction : scheduledTransactions) {
            if (createHeaders) {
                String newTitle = getTitle(transaction);
                if (title.isEmpty() || !title.equals(newTitle)) {
                    title = newTitle;
                    ScheduleItem item = new ScheduleHeader(newTitle, BigDecimal.valueOf(0));
                    mItems.add(item);
                }
            }
            ScheduleItem item;
            if (transaction.getOtherTransactionId() == null) {
                item = new ScheduleItem();
                item.Transaction = transaction;
            } else {
                item = new ScheduledTransferItem(transaction, scheduleDao.get(transaction.getOtherTransactionId()));
            }
            mItems.add(item);
        }
        if (createHeaders) {
            ScheduleItem header = null;
            for (ScheduleItem item : mItems) {
                if (item.IsHeader) {
                    header = item;
                } else if (header != null) {
                    Currency currency = mDatabase.getCurrencyDao().getForAccount(item.Transaction.getAccountId());
                    CurrencyRate rate = mDatabase.getCurrencyDao().getRate(currency.getId());
                    double r = rate != null && rate.getRate() != null ? rate.getRate() : 1;
                    ((ScheduleHeader) header).Amount = ((ScheduleHeader) header).Amount.add(item.Transaction.getAmount().multiply(BigDecimal.valueOf(r)));
                }
            }
        }
        notifyDataSetChanged();
    }

    public ScheduleItem getItem(int position) {
        return mItems.get(position);
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    @Override
    public int getItemViewType(int position) {
        ScheduleItem item = mItems.get(position);
        if (item.IsHeader)
            return 0;
        if (item.getClass() == ScheduledTransferItem.class)
            return 2;
        return 1;
    }

    private void processCurrencyForAccount(int accountId) {
        Currency currency = mCurrencies.get(accountId);
        if (currency == null) {
            currency = mDatabase.getCurrencyDao().getForAccount(accountId);
            currency.setPreserveDecimals(preserveDecimals);
            mCurrencies.put(accountId, currency);
        }
    }

    private void processAccount(int accountId) {
        String account = mAccounts.get(accountId);
        if (account == null) {
            account = mDatabase.getAccountDao().get(accountId).getName();
            mAccounts.put(accountId, account);
        }
    }

    private void processReceiver(int receiverId) {
        String receiver = mReceivers.get(receiverId);
        if (receiver == null) {
            receiver = mDatabase.getReceiverDao().get(receiverId).getName();
            mReceivers.put(receiverId, receiver);
        }
    }

    private void processCategory(int categoryId) {
        String category = mCategories.get(categoryId);
        if (category == null) {
            category = mDatabase.getCategoryDao().get(categoryId).getFullName();
            mCategories.put(categoryId, category != null ? category : "");
        }
    }

    private void processProject(int projectId) {
        String project = mProjects.get(projectId);
        if (project == null) {
            project = mDatabase.getProjectDao().get(projectId).getFullName();
            mProjects.put(projectId, project != null ? project : "");
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (mItems.get(position).IsHeader) {
            ScheduleItem item = mItems.get(position);
            ((ScheduledTransactionGroupHolder) holder).bind((ScheduleHeader) item, mMainCurrency);
        } else {
            boolean hasSplits = false;
            ScheduledTransaction transaction = mItems.get(position).Transaction;
            processCurrencyForAccount(transaction.getAccountId());
            processAccount(transaction.getAccountId());
            ScheduledTransaction otherTransaction = null;
            if (transaction.getOtherTransactionId() != null) {
                otherTransaction = ((ScheduledTransferItem) mItems.get(position)).OtherTransaction;
                processCurrencyForAccount(otherTransaction.getAccountId());
                processAccount(otherTransaction.getAccountId());
                if (otherTransaction.getProjectId() != null) {
                    processProject(otherTransaction.getProjectId());
                }
            } else {
                if (transaction.getReceiverId() != null) {
                    processReceiver(transaction.getReceiverId());
                }
                if (transaction.getCategoryId() != null) {
                    processCategory(transaction.getCategoryId());
                } else {
                    hasSplits = mDatabase.getScheduledTransactionDao().hasSplits(transaction.getId());
                }
            }
            if (transaction.getProjectId() != null) {
                processProject(transaction.getProjectId());
            }
            if (transaction.getOtherTransactionId() == null) {
                ((ScheduledTransactionHolder) holder).bind(transaction,
                        mCurrencies, mAccounts, mReceivers, mCategories, mProjects, hasSplits);
            } else {
                ((ScheduledTransferHolder) holder).bind(transaction, otherTransaction,
                        mCurrencies, mAccounts, mProjects);
            }
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(context.get());
        RecyclerView.ViewHolder viewHolder;
        switch (viewType) {
            case 0:
                viewHolder = new ScheduledTransactionGroupHolder(layoutInflater, parent);
                break;
            case 2:
                viewHolder = new ScheduledTransferHolder(layoutInflater, parent, showHeaders, dateFormat, clickListener);
                break;
            default:
                viewHolder = new ScheduledTransactionHolder(layoutInflater, parent, showHeaders, dateFormat, clickListener);
                break;
        }
        viewHolder.itemView.setOnLongClickListener(v -> {
            setPosition(viewHolder.getBindingAdapterPosition());
            return false;
        });
        return viewHolder;
    }

    @Override
    public void onDetachedFromRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onDetachedFromRecyclerView(recyclerView);
    }

    @Override
    public List<?> getAdapterData() {
        return mItems;
    }
}
