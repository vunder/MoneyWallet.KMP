package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.brandongogetap.stickyheaders.StickyLayoutManager;
import com.brandongogetap.stickyheaders.exposed.StickyHeader;
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;
import com.leinardi.android.speeddial.SpeedDialView;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.work.BackoffPolicy;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import org.greenrobot.eventbus.EventBus;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.HistoryScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.ScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.Dialogs.SchedulePostponeDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.ScheduleEditHistory;
import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Services.HistoryScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;
import ru.alexeystarchikov.moneywallet.Services.ScheduledTransactionsWorker;
import ru.alexeystarchikov.moneywallet.Services.ScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.Services.TransactionFactory;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper;

import static androidx.core.content.ContextCompat.getColor;

public class ScheduledTransactionListFragment extends Fragment {
    private static final String TAG = ScheduledTransactionListFragment.class.getName();

    public static ScheduledTransactionListFragment newInstance() {
        ScheduledTransactionListFragment fragment = new ScheduledTransactionListFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    private RecyclerView mScheduledTransactionRecyclerView;
    private ScheduledTransactionAdapter mAdapter;
    @Inject
    MoneyWalletDatabase mDatabase;

    public ScheduledTransactionListFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_scheduled_transactions, container, false);

        SpeedDialView speedDialView = view.findViewById(R.id.button_add);
        mScheduledTransactionRecyclerView = view.findViewById(R.id.scheduled_transaction_recycler_view);
        mScheduledTransactionRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE)
                    speedDialView.show();
                super.onScrollStateChanged(recyclerView, newState);
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 || dy < 0 && speedDialView.isShown())
                    speedDialView.hide();
            }
        });

        speedDialView.inflate(R.menu.menu_scheduled_transaction_add_action);
        speedDialView.setOnActionSelectedListener(actionItem -> {
            if (!mDatabase.getAccountDao().hasItems()) {
                if (getContext() != null) {
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.transaction_create_title)
                            .setMessage(R.string.transaction_cannot_create_without_accounts)
                            .setPositiveButton(R.string.dialog_ok, null)
                            .show();
                }
                return false;
            }

            switch (actionItem.getId()) {
                case R.id.add_scheduled_transaction:
                    Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), 0);
                    startActivity(scheduledTransactionIntent);
                    break;
                case R.id.add_transaction:
                    Intent transactionIntent = TransactionActivity.newIntent(getContext());
                    startActivity(transactionIntent);
                    break;
                case R.id.scan_qrcode:
                    ScannerHelper.startScanActivity(this);
                    break;
            }
            return false;
        });

        updateUI();

        return view;
    }

    private void updateUI() {
        if (getContext() == null)
            return;

        mAdapter = new ScheduledTransactionAdapter(mDatabase);
        StickyLayoutManager layoutManager = new StickyLayoutManager(getContext(), () -> mAdapter.getAdapterData());
        layoutManager.elevateHeaders(true);
        mScheduledTransactionRecyclerView.setLayoutManager(layoutManager);
        mScheduledTransactionRecyclerView.setAdapter(mAdapter);

        mDatabase.getScheduledTransactionDao()
                .getLiveSchedule()
                .observe(getViewLifecycleOwner(), scheduledTransactions -> {
                    mAdapter.setItems(scheduledTransactions);
                    mAdapter.notifyDataSetChanged();
                    launchBackgroundTasks(getContext(), !scheduledTransactions.isEmpty());
                });
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_scheduled_transactions, menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_schedule_add) {
            Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), 0);
            startActivity(scheduledTransactionIntent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        if (getContext() == null) {
            return super.onContextItemSelected(item);
        }

        int position;
        try {
            position = mAdapter.getPosition();
        } catch (Exception e) {
            Log.d(TAG, e.getLocalizedMessage(), e);
            return super.onContextItemSelected(item);
        }
        if (position >= mAdapter.mItems.size())
            return super.onContextItemSelected(item);

        ScheduledTransaction transaction = mAdapter.mItems.get(position).Transaction;
        if (transaction == null)
            return false;
        Currency currency = mDatabase.getCurrencyDao().getForAccount(transaction.getAccountId());
        if (getContext() != null) {
            boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
            currency.setPreserveDecimals(preserveDecimals);
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", Locale.getDefault());
        switch (item.getItemId()) {
            case R.id.schedule_item_menu_edit:
                Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), transaction.getId());
                startActivity(scheduledTransactionIntent);
                return true;
            case R.id.schedule_item_menu_execute:
                if (getContext() != null) {
                    boolean confirmExecution = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION, true);
                    if (confirmExecution) {
                        new AlertDialog.Builder(getContext())
                                .setTitle(R.string.schedule_execute_title)
                                .setMessage(String.format(getString(R.string.schedule_execute_message), sdf.format(transaction.getNextPayDate()), currency.amountToText(transaction.getAmount())))
                                .setNegativeButton(R.string.dialog_no, null)
                                .setPositiveButton(R.string.schedule_execute, (dialogInterface, what) -> executeScheduledTransaction(getContext(), mDatabase, transaction))
                                .show();
                    } else {
                        executeScheduledTransaction(getContext(), mDatabase, transaction);
                    }
                }
                return true;
            case R.id.schedule_item_menu_edit_and_execute:
                Intent transactionIntent = TransactionActivity.newScheduleExecuteIntent(getContext(), transaction.getId());
                startActivity(transactionIntent);
                return true;
            case R.id.schedule_item_menu_skip:
                if (getContext() != null) {
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.schedule_skip_title)
                            .setMessage(String.format(getString(R.string.schedule_skip_message), sdf.format(transaction.getNextPayDate()), currency.amountToText(transaction.getAmount())))
                            .setNegativeButton(R.string.dialog_no, null)
                            .setPositiveButton(R.string.schedule_skip, (dialogInterface, what) -> {
                                //Skipping item
                                List<ScheduledSplit> scheduledSplits = mDatabase.getScheduledTransactionDao().getSplits(transaction.getId());
                                ScheduledTransaction otherTransaction = transaction.getOtherTransactionId() != null ?
                                        mDatabase.getScheduledTransactionDao().get(transaction.getOtherTransactionId()) :
                                        null;
                                skipScheduledTransaction(mDatabase, transaction, otherTransaction);
                                //Updating history
                                updateScheduledHistory(mDatabase, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Skip);
                                if (ScheduledTransactionFactory.isNothingToExecute(transaction)) {
                                    updateScheduledHistory(mDatabase, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.NothingToExecute);
                                }
                            })
                            .show();
                    return true;
                }
                break;
            case R.id.schedule_item_menu_postpone:
                if (getActivity() != null) {
                    SchedulePostponeDialogFragment dialog = SchedulePostponeDialogFragment.newInstance(transaction.getNextPayDate());
                    dialog.setListener(date -> {
                        if (date.before(transaction.getNextPayDate())) {
                            new AlertDialog.Builder(getContext())
                                    .setTitle(R.string.schedule_postpone_wrong_date_title)
                                    .setMessage(R.string.schedule_postpone_wrong_date_message)
                                    .show();
                        } else {
                            //Postponing item
                            List<ScheduledSplit> scheduledSplits = mDatabase.getScheduledTransactionDao().getSplits(transaction.getId());
                            ScheduledTransaction otherTransaction = transaction.getOtherTransactionId() != null ?
                                    mDatabase.getScheduledTransactionDao().get(transaction.getOtherTransactionId()) :
                                    null;
                            postponeScheduledTransaction(transaction, otherTransaction, date);
                            //Updating history
                            updateScheduledHistory(mDatabase, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Postpone);
                        }
                    });
                    dialog.show(getActivity().getSupportFragmentManager(), "SchedulePostponeDialog");
                }
                return true;
            case R.id.schedule_item_menu_delete:
                if (getContext() != null) {
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.schedule_delete_title)
                            .setMessage(String.format(getString(R.string.schedule_delete_message), sdf.format(transaction.getNextPayDate()), currency.amountToText(transaction.getAmount())))
                            .setNegativeButton(R.string.dialog_no, null)
                            .setPositiveButton(R.string.budget_delete, (dialogInterface, what) -> {
                                //Removing items
                                List<ScheduledSplit> scheduledSplits = mDatabase.getScheduledTransactionDao().getSplits(transaction.getId());
                                ScheduledTransaction otherTransaction = transaction.getOtherTransactionId() != null ?
                                        mDatabase.getScheduledTransactionDao().get(transaction.getOtherTransactionId()) :
                                        null;
                                deleteScheduledTransaction(mDatabase, transaction, otherTransaction);
                                //Updating history
                                updateScheduledHistory(mDatabase, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Delete);
                            })
                            .show();
                    return true;
                }
                break;
            case R.id.schedule_item_menu_duplicate:
                scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), transaction.getId(), true);
                startActivity(scheduledTransactionIntent);
                return true;
        }
        return super.onContextItemSelected(item);
    }

    private void executeScheduledTransaction(Context context, MoneyWalletDatabase database, ScheduledTransaction transaction) {
        executeScheduledTransaction(context, database, transaction, true);
    }

    public static int executeScheduledTransaction(Context context, MoneyWalletDatabase database, ScheduledTransaction transaction, boolean sync) {
        //Executing item
        List<ScheduledSplit> scheduledSplits = database.getScheduledTransactionDao().getSplits(transaction.getId());
        ScheduledTransaction otherTransaction = transaction.getOtherTransactionId() != null
                ? database.getScheduledTransactionDao().get(transaction.getOtherTransactionId())
                : null;
        int id = doExecuteScheduledTransaction(context, database, transaction, otherTransaction, sync);
        //Updating history
        updateScheduledHistory(database, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Execute);
        if (ScheduledTransactionFactory.isNothingToExecute(transaction)) {
            updateScheduledHistory(database, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.NothingToExecute);
        }
        return id;
    }

    private static int doExecuteScheduledTransaction(Context context, MoneyWalletDatabase database,
                                                     ScheduledTransaction model,
                                                     ScheduledTransaction otherModel,
                                                     boolean sync) {
        //Adding new transaction
        Account account = database.getAccountDao().get(model.getAccountId());
        if (account.getBalance() == null) {
            account.setBalance(BigDecimal.valueOf(database.getAccountDao().getBalance(account.getId())));
            database.getAccountDao().update(account);
        }
        Account otherAccount = otherModel != null
                ? database.getAccountDao().get(otherModel.getAccountId())
                : null;
        if (otherAccount != null && otherAccount.getBalance() == null) {
            otherAccount.setBalance(BigDecimal.valueOf(database.getAccountDao().getBalance(otherAccount.getId())));
            database.getAccountDao().update(otherAccount);
        }
        account.setBalance(account.getBalance().add(model.getAmount()));
        database.getAccountDao().update(account);
        if (otherAccount != null) {
            otherAccount.setBalance(otherAccount.getBalance().add(model.getAmount().negate()));
            database.getAccountDao().update(otherAccount);
        }

        Transaction transaction = TransactionFactory.fromScheduledTransaction(model, database, context);
        transaction.setId((int) database.getTransactionDao().add(transaction));

        if (otherModel != null) {
            Transaction otherTransaction = TransactionFactory.fromScheduledTransaction(otherModel, database, context);
            otherTransaction.setOtherTransactionId(transaction.getId());
            otherTransaction.setId((int) database.getTransactionDao().add(otherTransaction));
            transaction.setOtherTransactionId(otherTransaction.getId());
            database.getTransactionDao().update(transaction);
        }

        if (sync) {
            TransactionNotification transactionNotification = ModelFactory.toNotification(database, transaction);
            EventBus.getDefault().post(new TransactionNotificationPair(null, transactionNotification));
        }

        //Skipping schedule
        skipScheduledTransaction(database, model, otherModel);

        return transaction.getId();
    }

    public static void skipScheduledTransaction(MoneyWalletDatabase database, ScheduledTransaction model, ScheduledTransaction otherModel) {
        model.setPayedCount(model.getPayedCount() + 1);
        if (otherModel != null) {
            otherModel.setPayedCount(model.getPayedCount());
        }
        if (ScheduledTransactionFactory.isNothingToExecute(model)) {
            //Nothing to execute more - delete schedule
            deleteScheduledTransaction(database, model, otherModel);
        } else {
            //Setting new execution date
            HistoryScheduledTransaction historyItem = database.getHistoryScheduledTransactionDao()
                    .getLastHistory(model.getId());
            Date nextPayDate;
            if (historyItem != null) {
                nextPayDate = ScheduledTransactionFactory.getNextPayDate(model, historyItem.getNextPayDate());
            } else {
                nextPayDate = ScheduledTransactionFactory.getNextPayDate(model);
            }
            model.setNextPayDate(nextPayDate);
            database.getScheduledTransactionDao().update(model);
            if (otherModel != null) {
                otherModel.setNextPayDate(model.getNextPayDate());
                database.getScheduledTransactionDao().update(otherModel);
            }
        }
    }

    private void postponeScheduledTransaction(ScheduledTransaction model,
                                              ScheduledTransaction otherModel, Date nextPayDate) {
        ScheduledTransactionDao dao = mDatabase.getScheduledTransactionDao();
        model.setNextPayDate(nextPayDate);
        dao.update(model);
        if (otherModel != null) {
            otherModel.setNextPayDate(nextPayDate);
            dao.update(otherModel);
        }
    }

    private static void deleteScheduledTransaction(MoneyWalletDatabase database, ScheduledTransaction model, ScheduledTransaction otherModel) {
        ScheduledTransactionDao dao = database.getScheduledTransactionDao();
        dao.removeSplits(model.getId());
        if (otherModel != null) {
            dao.remove(otherModel);
        }
        dao.remove(model);
    }

    public static void updateScheduledHistory(MoneyWalletDatabase database,
                                              ScheduledTransaction model,
                                              ScheduledTransaction otherModel,
                                              List<ScheduledSplit> scheduledSplits,
                                              ScheduleEditHistory editMode) {
        HistoryScheduledTransactionDao dao = database.getHistoryScheduledTransactionDao();
        HistoryScheduledTransaction historyScheduledTransaction = HistoryScheduledTransactionFactory.fromScheduledTransaction(model, editMode);
        if (historyScheduledTransaction != null) {
            historyScheduledTransaction.setId((int) dao.add(historyScheduledTransaction));
            if (otherModel != null) {
                HistoryScheduledTransaction otherHistoryScheduledTransaction = HistoryScheduledTransactionFactory.fromScheduledTransaction(otherModel, editMode);
                if (otherHistoryScheduledTransaction != null) {
                    otherHistoryScheduledTransaction.setType(ScheduleType.None);
                    otherHistoryScheduledTransaction.setOtherId(historyScheduledTransaction.getId());
                    otherHistoryScheduledTransaction.setId((int) dao.add(otherHistoryScheduledTransaction));
                    historyScheduledTransaction.setOtherId(otherHistoryScheduledTransaction.getId());
                    dao.update(historyScheduledTransaction);
                }
            } else {
                for (ScheduledSplit scheduledSplit : scheduledSplits) {
                    HistoryScheduledSplit historyScheduledSplit = HistoryScheduledTransactionFactory.fromScheduledSplit(scheduledSplit);
                    historyScheduledSplit.setParentId(historyScheduledTransaction.getId());
                    dao.add(historyScheduledSplit);
                }
            }
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        ScannerHelper.processScanResult(this, requestCode, resultCode, data);
    }

    private void launchBackgroundTasks(Context context, boolean enabled) {
        if (enabled) {
            Calendar now = Calendar.getInstance(Locale.getDefault());
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            DateTimeHelper.resetTime(calendar);
            calendar.set(Calendar.HOUR_OF_DAY, 12);
            if (now.after(calendar))
                calendar.add(Calendar.DATE, 1);

            PeriodicWorkRequest scheduleRequest = new PeriodicWorkRequest.Builder(ScheduledTransactionsWorker.class, 1, TimeUnit.DAYS, 15, TimeUnit.MINUTES)
                    .setInitialDelay(calendar.getTimeInMillis() - now.getTimeInMillis(), TimeUnit.MILLISECONDS)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS, TimeUnit.MILLISECONDS)
                    .build();

            ExistingPeriodicWorkPolicy policy = ExistingPeriodicWorkPolicy.KEEP;
            try {
                List<WorkInfo> info = WorkManager.getInstance(context).getWorkInfosForUniqueWork("ScheduledTransactions").get();
                if (info.isEmpty() || info.get(0).getState().isFinished()) {
                    policy = ExistingPeriodicWorkPolicy.REPLACE;
                }
            } catch (ExecutionException | InterruptedException ignored) {
                policy = ExistingPeriodicWorkPolicy.REPLACE;
            }

            WorkManager.getInstance(context).enqueueUniquePeriodicWork("ScheduledTransactions", policy, scheduleRequest);
            WorkManager.getInstance(context).cancelUniqueWork("ScheduleExecution");
        } else {
            WorkManager.getInstance(context).cancelUniqueWork("ScheduledTransactions");
        }
    }


    private static class ScheduleItem {
        public ScheduledTransaction Transaction;
        boolean IsHeader;
    }

    private static class ScheduleHeader extends ScheduleItem
            implements StickyHeader {
        private String GroupTitle;
        public BigDecimal Amount;

        private ScheduleHeader(String title, BigDecimal amount) {
            GroupTitle = title;
            Amount = amount;
            IsHeader = true;
        }
    }

    private static class ScheduledTransferItem extends ScheduleItem {
        private ScheduledTransaction OtherTransaction;

        private ScheduledTransferItem(ScheduledTransaction transaction, ScheduledTransaction otherTransaction) {
            this.Transaction = transaction;
            this.OtherTransaction = otherTransaction;
        }
    }

    private class ScheduledTransactionHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {
        private ScheduledTransaction mTransaction;
        private TextView mYearTextView;
        private TextView mDateTextView;
        private ImageView mIconTextView;
        private TextView mAmountTextView;
        private TextView mAccountTextView;
        private TextView mReceiverTextView;
        private TextView mCategoryTextView;
        private TextView mProjectTextView;
        private TextView mMemoTextView;

        private ScheduledTransactionHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_scheduled_transaction, parent, false));

            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
            mIconTextView = itemView.findViewById(R.id.schedule_icon);
            mYearTextView = itemView.findViewById(R.id.schedule_date_year);
            mDateTextView = itemView.findViewById(R.id.schedule_date);
            mAmountTextView = itemView.findViewById(R.id.schedule_amount);
            mAccountTextView = itemView.findViewById(R.id.schedule_account);
            mReceiverTextView = itemView.findViewById(R.id.schedule_receiver);
            mCategoryTextView = itemView.findViewById(R.id.schedule_category);
            mProjectTextView = itemView.findViewById(R.id.schedule_project);
            mMemoTextView = itemView.findViewById(R.id.schedule_memo);
        }

        public void bind(ScheduledTransaction transaction,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> receivers,
                         Dictionary<Integer, String> categories,
                         Dictionary<Integer, String> projects,
                         boolean hasSplits) {
            if (getContext() == null)
                return;

            mTransaction = transaction;
            boolean once = mTransaction.getType() == ScheduleType.Once;
            mIconTextView.setImageResource(once ?
                    R.drawable.ic_insert_invitation_black_24dp :
                    R.drawable.ic_repeat_black_24dp
            );
            int year = DateTimeHelper.getYear(mTransaction.getNextPayDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(String.format(Locale.getDefault(), "%d", year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
            mDateTextView.setText(dateFormat.format(mTransaction.getNextPayDate()));
            mAmountTextView.setText(currencies.get(mTransaction.getAccountId()).amountToText(mTransaction.getAmount()));
            if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0) {
                mAmountTextView.setTextColor(getColor(getContext(), R.color.amountNegative));
            } else {
                mAmountTextView.setTextColor(getColor(getContext(), R.color.amountPositive));
            }
            mAccountTextView.setText(accounts.get(mTransaction.getAccountId()));
            if (mTransaction.getReceiverId() != null) {
                mReceiverTextView.setText(receivers.get(mTransaction.getReceiverId()));
                mReceiverTextView.setVisibility(View.VISIBLE);
            } else {
                mReceiverTextView.setVisibility(View.GONE);
            }
            if (mTransaction.getCategoryId() != null) {
                mCategoryTextView.setText(categories.get(mTransaction.getCategoryId()));
                mCategoryTextView.setVisibility(View.VISIBLE);
            } else if (hasSplits) {
                mCategoryTextView.setText(R.string.has_splits_text);
                mCategoryTextView.setVisibility(View.VISIBLE);
            } else {
                mCategoryTextView.setVisibility(View.GONE);
            }
            if (mTransaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(mTransaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else if (hasSplits) {
                mProjectTextView.setText(R.string.has_splits_text);
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                memo = MemoTemplatesHelper.processTemplates(getContext(), memo,
                        mTransaction.getNextPayDate());
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
        }

        @Override
        public void onClick(View view) {
            Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), mTransaction.getId());
            startActivity(scheduledTransactionIntent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_schedule_item, contextMenu);
            }
        }
    }

    private class ScheduledTransferHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {
        private ScheduledTransaction mTransaction;
        private TextView mYearTextView;
        private TextView mDateTextView;
        private ImageView mIconTextView;
        private TextView mAmountTextView;
        private TextView mAccountTextView;
        private TextView mDestTextView;
        private TextView mSourceTextView;
        private TextView mProjectTextView;
        private TextView mMemoTextView;

        private ScheduledTransferHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_scheduled_transfer, parent, false));

            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
            mIconTextView = itemView.findViewById(R.id.scheduled_transfer_icon);
            mYearTextView = itemView.findViewById(R.id.scheduled_transfer_date_year);
            mDateTextView = itemView.findViewById(R.id.scheduled_transfer_date);
            mAmountTextView = itemView.findViewById(R.id.scheduled_transfer_amount);
            mAccountTextView = itemView.findViewById(R.id.scheduled_transfer_account);
            mDestTextView = itemView.findViewById(R.id.scheduled_transfer_dest);
            mSourceTextView = itemView.findViewById(R.id.scheduled_transfer_source);
            mProjectTextView = itemView.findViewById(R.id.scheduled_transfer_project);
            mMemoTextView = itemView.findViewById(R.id.scheduled_transfer_memo);
        }

        public void bind(ScheduledTransaction transaction,
                         ScheduledTransaction otherTransaction,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> projects) {
            mTransaction = transaction;
            boolean once = mTransaction.getType() == ScheduleType.Once;
            mIconTextView.setImageResource(once ?
                    R.drawable.ic_insert_invitation_black_24dp :
                    R.drawable.ic_repeat_black_24dp
            );
            int year = DateTimeHelper.getYear(mTransaction.getNextPayDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(String.format(Locale.getDefault(), "%d", year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
            mDateTextView.setText(dateFormat.format(mTransaction.getNextPayDate()));
            mAmountTextView.setText(
                    currencies.get(mTransaction.getAccountId())
                            .amountToText(mTransaction.getAmount())
            );
            mAccountTextView.setText(accounts.get(mTransaction.getAccountId()));
            mDestTextView.setText(
                    String.format(
                            getString(R.string.schedule_transfer_dest),
                            accounts.get(mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? otherTransaction.getAccountId() : mTransaction.getAccountId())
                    )
            );
            mSourceTextView.setText(
                    String.format(
                            getString(R.string.schedule_transfer_source),
                            accounts.get(mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? mTransaction.getAccountId() : otherTransaction.getAccountId())
                    )
            );
            if (mTransaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(mTransaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                if (getContext() != null) {
                    memo = MemoTemplatesHelper.processTemplates(getContext(), memo,
                            mTransaction.getNextPayDate());
                }
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
        }

        @Override
        public void onClick(View view) {
            Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), mTransaction.getId());
            startActivity(scheduledTransactionIntent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_schedule_item, contextMenu);
            }
        }

    }

    private static class ScheduledTransactionGroupHolder extends RecyclerView.ViewHolder {
        private TextView mTitleTextView;
        private TextView mAmountTextView;

        private ScheduledTransactionGroupHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_scheduled_transaction_group, parent, false));

            mTitleTextView = itemView.findViewById(R.id.schedule_group_title);
            mAmountTextView = itemView.findViewById(R.id.schedule_group_amount);
        }

        public void bind(ScheduleHeader item, Currency currency) {
            mTitleTextView.setText(item.GroupTitle);
            mAmountTextView.setText(currency.amountToText(item.Amount));
        }
    }

    private class ScheduledTransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>
            implements StickyHeaderHandler {

        private MoneyWalletDatabase mDatabase;
        private List<ScheduleItem> mItems = new ArrayList<>();
        private Currency mMainCurrency;
        private boolean preserveDecimals;
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
        private Dictionary<Integer, String> mAccounts = new Hashtable<>();
        private Dictionary<Integer, String> mReceivers = new Hashtable<>();
        private Dictionary<Integer, String> mCategories = new Hashtable<>();
        private Dictionary<Integer, String> mProjects = new Hashtable<>();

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
            Calendar monthCalendar = Calendar.getInstance();
            DateTimeHelper.resetTime(calendar);
            monthCalendar.set(Calendar.YEAR, calendar.get(Calendar.YEAR));
            monthCalendar.set(Calendar.MONTH, calendar.get(Calendar.MONTH));
            monthCalendar.set(Calendar.DAY_OF_MONTH, 1);

            if (transaction.getNextPayDate().before(now))
                return getString(R.string.schedule_group_expired);
            if (transaction.getNextPayDate().before(week))
                return getString(R.string.schedule_group_week);
            if (transaction.getNextPayDate().before(monthCalendar.getTime()))
                return getString(R.string.schedule_group_month);
            return getString(R.string.schedule_group_later);
        }

        private ScheduledTransactionAdapter(MoneyWalletDatabase database) {
            mDatabase = database;
            preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        }

        void setItems(List<ScheduledTransaction> scheduledTransactions) {
            if (getContext() != null) {
                mMainCurrency = mDatabase.getCurrencyDao().getMainCurrency();
                mMainCurrency.setPreserveDecimals(preserveDecimals);
                mItems.clear();
                String title = "";
                ScheduledTransactionDao scheduleDao = mDatabase.getScheduledTransactionDao();
                for (ScheduledTransaction transaction : scheduledTransactions) {
                    String newTitle = getTitle(transaction);
                    if (title.isEmpty() || !title.equals(newTitle)) {
                        title = newTitle;
                        ScheduleItem item = new ScheduleHeader(newTitle, BigDecimal.valueOf(0));
                        mItems.add(item);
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
                mProjects.put(projectId, project);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (mItems.get(position).IsHeader) {
                ScheduleItem item = mItems.get(position);
                ((ScheduledTransactionGroupHolder) holder).bind((ScheduleHeader) item, mMainCurrency);
            } else if (getContext() != null) {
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
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            RecyclerView.ViewHolder viewHolder;
            switch (viewType) {
                case 0:
                    viewHolder = new ScheduledTransactionGroupHolder(layoutInflater, parent);
                    break;
                case 2:
                    viewHolder = new ScheduledTransactionListFragment.ScheduledTransferHolder(layoutInflater, parent);
                    break;
                default:
                    viewHolder = new ScheduledTransactionListFragment.ScheduledTransactionHolder(layoutInflater, parent);
                    break;
            }
            viewHolder.itemView.setOnLongClickListener(v -> {
                setPosition(viewHolder.getAdapterPosition());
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
}
