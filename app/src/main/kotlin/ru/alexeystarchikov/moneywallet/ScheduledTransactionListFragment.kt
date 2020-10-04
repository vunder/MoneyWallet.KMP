package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import com.brandongogetap.stickyheaders.StickyLayoutManager;
import com.leinardi.android.speeddial.SpeedDialView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContract;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.work.BackoffPolicy;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.ScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.Dialogs.SchedulePostponeDialogFragment;
import ru.alexeystarchikov.moneywallet.eventbus.EventBus;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory;
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.RecyclerView.ScheduledTransactions.ScheduledTransactionAdapter;
import ru.alexeystarchikov.moneywallet.Services.ScheduledTransactionsWorker;
import ru.alexeystarchikov.moneywallet.Services.ScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper;
import ru.alexeystarchikov.moneywallet.helpers.ScheduledTransactionHelper;

public class ScheduledTransactionListFragment extends Fragment {
    private static final String TAG = ScheduledTransactionListFragment.class.getName();

    public static ScheduledTransactionListFragment newInstance() {
        ScheduledTransactionListFragment fragment = new ScheduledTransactionListFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    EventBus eventBus;

    private RecyclerView mScheduledTransactionRecyclerView;
    private ScheduledTransactionAdapter mAdapter;
    private ScannerHelper.ScanQRCodeLifecycleObserver observer;

    public ScheduledTransactionListFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            observer = new ScannerHelper.ScanQRCodeLifecycleObserver(
                    getActivity().getActivityResultRegistry(),
                    result -> ScannerHelper.processScanResult(getActivity(), result.getResultCode(), result.getData())
            );
            getLifecycle().addObserver(observer);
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
                    Intent scheduledTransactionIntent = TransactionActivity.Companion.newScheduledIntent(getContext(), 0);
                    startActivity(scheduledTransactionIntent);
                    break;
                case R.id.add_transaction:
                    Intent transactionIntent = TransactionActivity.Companion.newIntent(getContext());
                    startActivity(transactionIntent);
                    break;
                case R.id.scan_qrcode:
                    observer.scan();
                    break;
            }
            return false;
        });

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        updateUI();
    }

    private ActivityResultLauncher<Integer> contract = registerForActivityResult(
            new ScheduleEditActivityContract(),
            result -> {
            }
    );

    private void updateUI() {
        if (getContext() == null)
            return;

        mAdapter = new ScheduledTransactionAdapter(
                getContext(),
                mDatabase,
                id -> contract.launch((int) id));
        StickyLayoutManager layoutManager = new StickyLayoutManager(getContext(), mAdapter);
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
            Intent scheduledTransactionIntent = TransactionActivity.Companion.newScheduledIntent(getContext(), 0);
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
        if (position >= mAdapter.getItemCount())
            return super.onContextItemSelected(item);

        ScheduledTransaction transaction = mAdapter.getItem(position).getTransaction();
        if (transaction == null)
            return false;
        Currency currency = mDatabase.getCurrencyDao().getForAccount(transaction.getAccountId());
        if (getContext() != null) {
            boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
            currency.setPreserveDecimals(preserveDecimals);
        }
        SimpleDateFormat sdf = new SimpleDateFormat(PreferencesHelper.getTransactionDateFormat(PreferenceManager.getDefaultSharedPreferences(getContext())), Locale.getDefault());
        switch (item.getItemId()) {
            case R.id.schedule_item_menu_edit:
                Intent scheduledTransactionIntent = TransactionActivity.Companion.newScheduledIntent(getContext(), transaction.getId());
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
                Intent transactionIntent = TransactionActivity.Companion.newScheduleExecuteIntent(getContext(), transaction.getId());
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
                                ScheduledTransactionHelper.skipScheduledTransaction(mDatabase, transaction, otherTransaction);
                                //Updating history
                                ScheduledTransactionHelper.updateScheduledHistory(mDatabase, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Skip);
                                if (ScheduledTransactionFactory.isNothingToExecute(transaction)) {
                                    ScheduledTransactionHelper.updateScheduledHistory(mDatabase, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.NothingToExecute);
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
                            ScheduledTransactionHelper.updateScheduledHistory(mDatabase, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Postpone);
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
                                ScheduledTransactionHelper.deleteScheduledTransaction(mDatabase, transaction, otherTransaction);
                                //Updating history
                                ScheduledTransactionHelper.updateScheduledHistory(mDatabase, transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Delete);
                            })
                            .show();
                    return true;
                }
                break;
            case R.id.schedule_item_menu_duplicate:
                scheduledTransactionIntent = TransactionActivity.Companion.newScheduledIntent(getContext(), transaction.getId(), true);
                startActivity(scheduledTransactionIntent);
                return true;
        }
        return super.onContextItemSelected(item);
    }

    private void executeScheduledTransaction(Context context, MoneyWalletDatabase database, ScheduledTransaction transaction) {
        ScheduledTransactionHelper.executeScheduledTransaction(context, database, transaction, true, eventBus);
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

    private void launchBackgroundTasks(Context context, boolean enabled) {
        if (enabled) {
            ExistingPeriodicWorkPolicy policy = ExistingPeriodicWorkPolicy.KEEP;
            try {
                List<WorkInfo> info = WorkManager.getInstance(context).getWorkInfosForUniqueWork(ScheduledTransactionsWorker.JOB_UNIQUE_NAME).get();
                if (info.isEmpty() || info.get(0).getState().isFinished()) {
                    policy = ExistingPeriodicWorkPolicy.REPLACE;
                } else if (info.get(0).getState() == WorkInfo.State.ENQUEUED) {
                    return;
                }
            } catch (ExecutionException | InterruptedException ignored) {
                policy = ExistingPeriodicWorkPolicy.REPLACE;
            }

            Calendar now = Calendar.getInstance(Locale.getDefault());
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            DateTimeHelper.resetTime(calendar);
            calendar.set(Calendar.HOUR_OF_DAY, 12);
            if (now.after(calendar))
                calendar.add(Calendar.DATE, 1);

            PeriodicWorkRequest scheduleRequest = new PeriodicWorkRequest.Builder(ScheduledTransactionsWorker.class, 1, TimeUnit.DAYS)
                    .setInitialDelay(calendar.getTimeInMillis() - now.getTimeInMillis(), TimeUnit.MILLISECONDS)
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS, TimeUnit.MILLISECONDS)
                    .build();

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(ScheduledTransactionsWorker.JOB_UNIQUE_NAME, policy, scheduleRequest);
        } else {
            WorkManager.getInstance(context).cancelUniqueWork(ScheduledTransactionsWorker.JOB_UNIQUE_NAME);
        }
    }

    public class ScheduleEditActivityContract extends ActivityResultContract<Integer, String> {
        @NonNull
        @Override
        public Intent createIntent(@NonNull Context context, Integer input) {
            return TransactionActivity.Companion.newScheduledIntent(getContext(), input);
        }

        @Override
        public String parseResult(int resultCode, @Nullable Intent intent) {
            return null;
        }
    }
}
