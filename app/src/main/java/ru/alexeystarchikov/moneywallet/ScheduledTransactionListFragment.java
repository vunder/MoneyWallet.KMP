package ru.alexeystarchikov.moneywallet;


import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.v4.app.Fragment;
import android.support.v7.app.AlertDialog;
import android.support.v7.widget.RecyclerView;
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
import android.widget.Toast;

import com.brandongogetap.stickyheaders.StickyLayoutManager;
import com.brandongogetap.stickyheaders.exposed.StickyHeader;
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;
import ru.alexeystarchikov.moneywallet.Dao.HistoryScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.ScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.Dialogs.SchedulePostponeDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.HistoryScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.ScheduleEditHistory;
import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledSplit;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Services.HistoryScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.Services.ScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.Services.SynchronizationService;
import ru.alexeystarchikov.moneywallet.Services.TransactionFactory;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;

import static android.support.v4.content.ContextCompat.getColor;


/**
 * A simple {@link Fragment} subclass.
 * Use the {@link ScheduledTransactionListFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class ScheduledTransactionListFragment extends Fragment {

    private static final String TAG = BudgetListFragment.class.getName();

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @return A new instance of fragment ScheduledTransactionListFragment.
     */
    public static ScheduledTransactionListFragment newInstance() {
        ScheduledTransactionListFragment fragment = new ScheduledTransactionListFragment();
        Bundle args = new Bundle();
//        args.putString(ARG_PARAM1, param1);
//        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    private RecyclerView mScheduledTransactionRecyclerView;
    private ScheduledTransactionListFragment.ScheduledTransactionAdapter mAdapter;

    public ScheduledTransactionListFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
//        if (getArguments() != null) {
//            mParam1 = getArguments().getString(ARG_PARAM1);
//            mParam2 = getArguments().getString(ARG_PARAM2);
//        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_scheduled_transactions, container, false);
        mScheduledTransactionRecyclerView = view.findViewById(R.id.scheduled_transaction_recycler_view);

        updateUI();

        return view;
    }

    private void updateUI() {
        if (getContext() == null)
            return;

        mAdapter = new ScheduledTransactionListFragment.ScheduledTransactionAdapter(null);
        StickyLayoutManager layoutManager = new StickyLayoutManager(getContext().getApplicationContext(), () -> mAdapter.getAdapterData());
        layoutManager.elevateHeaders(true);
        mScheduledTransactionRecyclerView.setLayoutManager(layoutManager);
//        mScheduledTransactionRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mScheduledTransactionRecyclerView.setAdapter(mAdapter);

        MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getScheduledTransactionDao()
                .getLiveSchedule()
                .observe(this, scheduledTransactions -> {
                    mAdapter.setItems(scheduledTransactions);
                    mAdapter.notifyDataSetChanged();
                });
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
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
    public boolean onContextItemSelected(MenuItem item) {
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
        ScheduledTransaction transaction = mAdapter.mItems.get(position).Transaction;
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
        Currency currency = db.getCurrencyDao().getForAccount(transaction.getAccountId());
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", Locale.getDefault());
        switch (item.getItemId()) {
            case R.id.schedule_item_menu_edit:
                Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), transaction.getId());
                startActivity(scheduledTransactionIntent);
                return true;
            case R.id.schedule_item_menu_execute:
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.schedule_execute_title)
                        .setMessage(String.format(getString(R.string.schedule_execute_message), sdf.format(transaction.getNextPayDate()), currency.amountToText(transaction.getAmount())))
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.schedule_execute, (dialogInterface, what) -> {
                            //Skipping item
                            List<ScheduledSplit> scheduledSplits = db.getScheduledTransactionDao().getSplits(transaction.getId());
                            ScheduledTransaction otherTransaction = transaction.getOtherTransactionId() != null ?
                                    db.getScheduledTransactionDao().get(transaction.getOtherTransactionId()) :
                                    null;
                            executeScheduledTransaction(getActivity(), transaction, otherTransaction);
                            //Updating history
                            updateScheduledHistory(getContext(), transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Execute);
                            if (ScheduledTransactionFactory.isNothingToExecute(transaction)) {
                                updateScheduledHistory(getContext(), transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.NothingToExecute);
                            }
                            //Updating UI
                            mAdapter.setItems(db.getScheduledTransactionDao().getSchedule());
                            mAdapter.notifyDataSetChanged();
                        })
                        .show();
                return true;
            case R.id.schedule_item_menu_edit_and_execute:
                Toast.makeText(getContext(), "Edit and execute schedule #" + transaction.getAmount().toString(), Toast.LENGTH_SHORT).show();
                return true;
            case R.id.schedule_item_menu_skip:
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.schedule_skip_title)
                        .setMessage(String.format(getString(R.string.schedule_skip_message), sdf.format(transaction.getNextPayDate()), currency.amountToText(transaction.getAmount())))
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.schedule_skip, (dialogInterface, what) -> {
                            //Skipping item
                            List<ScheduledSplit> scheduledSplits = db.getScheduledTransactionDao().getSplits(transaction.getId());
                            ScheduledTransaction otherTransaction = transaction.getOtherTransactionId() != null ?
                                    db.getScheduledTransactionDao().get(transaction.getOtherTransactionId()) :
                                    null;
                            skipScheduledTransaction(getContext(), transaction, otherTransaction);
                            //Updating history
                            updateScheduledHistory(getContext(), transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Skip);
                            if (ScheduledTransactionFactory.isNothingToExecute(transaction)) {
                                updateScheduledHistory(getContext(), transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.NothingToExecute);
                            }
                            //Updating UI
                            mAdapter.setItems(db.getScheduledTransactionDao().getSchedule());
                            mAdapter.notifyDataSetChanged();
                        })
                        .show();
                return true;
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
                            List<ScheduledSplit> scheduledSplits = db.getScheduledTransactionDao().getSplits(transaction.getId());
                            ScheduledTransaction otherTransaction = transaction.getOtherTransactionId() != null ?
                                    db.getScheduledTransactionDao().get(transaction.getOtherTransactionId()) :
                                    null;
                            postponeScheduledTransaction(getContext(), transaction, otherTransaction, date);
                            //Updating history
                            updateScheduledHistory(getContext(), transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Postpone);
                            //Updating UI
                            mAdapter.setItems(db.getScheduledTransactionDao().getSchedule());
                            mAdapter.notifyDataSetChanged();
                        }
                    });
                    dialog.show(getActivity().getSupportFragmentManager(), "SchedulePostponeDialog");
                }
                return true;
            case R.id.schedule_item_menu_delete:
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.schedule_delete_title)
                        .setMessage(String.format(getString(R.string.schedule_delete_message), sdf.format(transaction.getNextPayDate()), currency.amountToText(transaction.getAmount())))
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.budget_delete, (dialogInterface, what) -> {
                            //Removing items
                            List<ScheduledSplit> scheduledSplits = db.getScheduledTransactionDao().getSplits(transaction.getId());
                            ScheduledTransaction otherTransaction = transaction.getOtherTransactionId() != null ?
                                    db.getScheduledTransactionDao().get(transaction.getOtherTransactionId()) :
                                    null;
                            deleteScheduledTransaction(getContext(), transaction, otherTransaction);
                            //Updating history
                            updateScheduledHistory(getContext(), transaction, otherTransaction, scheduledSplits, ScheduleEditHistory.Delete);
                            //Updating UI
                            mAdapter.setItems(db.getScheduledTransactionDao().getSchedule());
                            mAdapter.notifyDataSetChanged();
                        })
                        .show();
                return true;
            case R.id.schedule_item_menu_duplicate:
                scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), transaction.getId(), true);
                startActivity(scheduledTransactionIntent);
                return true;
        }
        return super.onContextItemSelected(item);
    }

    private void executeScheduledTransaction(Activity activity, ScheduledTransaction model,
                                             ScheduledTransaction otherModel) {
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(activity.getApplicationContext());
        //Adding new transaction
        Account account = db.getAccountDao().get(model.getAccountId());
        if (account.getBalance() == null) {
            account.setBalance(BigDecimal.valueOf(db.getAccountDao().getBalance(account.getId())));
            db.getAccountDao().update(account);
        }
        Account otherAccount = otherModel != null ?
                db.getAccountDao().get(otherModel.getAccountId()) :
                null;
        if (otherAccount != null && otherAccount.getBalance() == null) {
            otherAccount.setBalance(BigDecimal.valueOf(db.getAccountDao().getBalance(otherAccount.getId())));
            db.getAccountDao().update(otherAccount);
        }
        account.setBalance(account.getBalance().add(model.getAmount()));
        db.getAccountDao().update(account);
        if (otherAccount != null) {
            otherAccount.setBalance(otherAccount.getBalance().add(model.getAmount().negate()));
            db.getAccountDao().update(otherAccount);
        }

        Transaction transaction = TransactionFactory.fromScheduledTransaction(model, activity);
        transaction.setId((int) db.getTransactionDao().add(transaction));

        if (otherModel != null) {
            Transaction otherTransaction = TransactionFactory.fromScheduledTransaction(otherModel, activity);
            otherTransaction.setOtherTransactionId(transaction.getId());
            otherTransaction.setId((int) db.getTransactionDao().add(otherTransaction));
            transaction.setOtherTransactionId(otherTransaction.getId());
            db.getTransactionDao().update(transaction);
        }

        TransactionModel newTransaction = TransactionModel.toTransactionModel(transaction.getId(), activity);
        SynchronizationService.getInstance(activity).sendTransaction(null, newTransaction);

        //Skipping schedule
        skipScheduledTransaction(activity, model, otherModel);
    }

    private void skipScheduledTransaction(Context context, ScheduledTransaction model, ScheduledTransaction otherModel) {
        model.setPayedCount(model.getPayedCount() + 1);
        if (otherModel != null) {
            otherModel.setPayedCount(model.getPayedCount());
        }
        if (ScheduledTransactionFactory.isNothingToExecute(model)) {
            //Nothing to execute more - delete schedule
            deleteScheduledTransaction(context, model, otherModel);
        } else {
            //Setting new execution date
            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(context.getApplicationContext());
            HistoryScheduledTransaction historyItem = db
                    .getHistoryScheduledTransactionDao()
                    .getLastHistory(model.getId());
            Date nextPayDate;
            if (historyItem != null) {
                nextPayDate = ScheduledTransactionFactory.getNextPayDate(model, historyItem.getNextPayDate());
            } else {
                nextPayDate = ScheduledTransactionFactory.getNextPayDate(model);
            }
            model.setNextPayDate(nextPayDate);
            db.getScheduledTransactionDao().update(model);
            if (otherModel != null) {
                otherModel.setNextPayDate(model.getNextPayDate());
                db.getScheduledTransactionDao().update(otherModel);
            }
        }
    }

    private void postponeScheduledTransaction(Context context, ScheduledTransaction model,
                                              ScheduledTransaction otherModel, Date nextPayDate) {
        ScheduledTransactionDao dao = MoneyWalletDatabase.getInstance(context.getApplicationContext()).getScheduledTransactionDao();
        model.setNextPayDate(nextPayDate);
        dao.update(model);
        if (otherModel != null) {
            otherModel.setNextPayDate(nextPayDate);
            dao.update(otherModel);
        }
    }

    private void deleteScheduledTransaction(Context context, ScheduledTransaction model, ScheduledTransaction otherModel) {
        ScheduledTransactionDao dao = MoneyWalletDatabase.getInstance(context.getApplicationContext())
                .getScheduledTransactionDao();
        dao.removeSplits(model.getId());
        if (otherModel != null) {
            dao.remove(otherModel);
        }
        dao.remove(model);
    }

    private void updateScheduledHistory(Context context, ScheduledTransaction model, ScheduledTransaction otherModel,
                                        List<ScheduledSplit> scheduledSplits, ScheduleEditHistory editMode) {
        HistoryScheduledTransactionDao dao = MoneyWalletDatabase.getInstance(context.getApplicationContext())
                .getHistoryScheduledTransactionDao();
        HistoryScheduledTransaction historyScheduledTransaction = HistoryScheduledTransactionFactory.fromScheduledTransaction(model, editMode);
        historyScheduledTransaction.setId((int) dao.add(historyScheduledTransaction));
        if (otherModel != null) {
            HistoryScheduledTransaction otherHistoryScheduledTransaction = HistoryScheduledTransactionFactory.fromScheduledTransaction(otherModel, editMode);
            otherHistoryScheduledTransaction.setType(ScheduleType.None);
            otherHistoryScheduledTransaction.setOtherId(historyScheduledTransaction.getId());
            otherHistoryScheduledTransaction.setId((int) dao.add(otherHistoryScheduledTransaction));
            historyScheduledTransaction.setOtherId(otherHistoryScheduledTransaction.getId());
            dao.update(historyScheduledTransaction);
        } else {
            for (ScheduledSplit scheduledSplit : scheduledSplits) {
                HistoryScheduledSplit historyScheduledSplit = HistoryScheduledTransactionFactory.fromScheduledSplit(scheduledSplit);
                historyScheduledSplit.setParentId(historyScheduledTransaction.getId());
                dao.add(historyScheduledSplit);
            }
        }
    }

    private class ScheduleItem {
        public ScheduledTransaction Transaction;
        boolean IsHeader;
    }

    private class ScheduleHeader extends ScheduleItem
            implements StickyHeader {
        private String GroupTitle;
        public BigDecimal Amount;

        private ScheduleHeader(String title, BigDecimal amount) {
            GroupTitle = title;
            Amount = amount;
            IsHeader = true;
        }
    }

    private class ScheduledTransferItem extends ScheduleItem {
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
                         Dictionary<Integer, String> projects) {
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
            } else {
                mCategoryTextView.setVisibility(View.GONE);
            }
            if (mTransaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(mTransaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim() : "";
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
        private ScheduledTransaction mOtherTransaction;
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
            mOtherTransaction = otherTransaction;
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
                            accounts.get(mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? mOtherTransaction.getAccountId() : mTransaction.getAccountId())
                    )
            );
            mSourceTextView.setText(
                    String.format(
                            getString(R.string.schedule_transfer_source),
                            accounts.get(mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? mTransaction.getAccountId() : mOtherTransaction.getAccountId())
                    )
            );
            if (mTransaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(mTransaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim() : "";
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

    private class ScheduledTransactionGroupHolder extends RecyclerView.ViewHolder {

        private TextView mTitleTextView;
        private TextView mAmountTextView;
        private ScheduleHeader mItem;

        private ScheduledTransactionGroupHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_scheduled_transaction_group, parent, false));

            mTitleTextView = itemView.findViewById(R.id.schedule_group_title);
            mAmountTextView = itemView.findViewById(R.id.schedule_group_amount);
        }

        public void bind(ScheduleHeader item, Currency currency) {
            mItem = item;
            mTitleTextView.setText(mItem.GroupTitle);
            mAmountTextView.setText(currency.amountToText(mItem.Amount));
        }

    }

    private class ScheduledTransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder>
            implements StickyHeaderHandler{

        private List<ScheduleItem> mItems = new ArrayList<>();
        private Currency mMainCurrency;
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
            calendar.set(Calendar.AM_PM, Calendar.AM);
            calendar.set(Calendar.HOUR, 0);
            calendar.set(Calendar.MINUTE, 0);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            Date now = calendar.getTime();
            int dof = calendar.get(Calendar.DAY_OF_WEEK);
            int fdof = calendar.getActualMinimum(Calendar.DAY_OF_WEEK);
            int shift = 7 + (fdof - dof);
            shift += 1;//!!! because of weeks numbers
            while (shift > 7)
            {
                shift -= 7;
            }
            calendar.add(Calendar.DATE, shift);
            Date week = calendar.getTime();
            calendar.add(Calendar.DATE, -shift);
            calendar.add(Calendar.MONTH, 1);
            Calendar monthCalendar = Calendar.getInstance();
            monthCalendar.set(Calendar.AM_PM, Calendar.AM);
            monthCalendar.set(Calendar.HOUR, 0);
            monthCalendar.set(Calendar.MINUTE, 0);
            monthCalendar.set(Calendar.SECOND, 0);
            monthCalendar.set(Calendar.MILLISECOND, 0);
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

        private ScheduledTransactionAdapter(List<ScheduledTransaction> scheduledTransactions) {
            if (scheduledTransactions != null) {
                setItems(scheduledTransactions);
            }
        }

        void setItems(List<ScheduledTransaction> scheduledTransactions) {
            if (getContext() != null) {
                mMainCurrency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getCurrencyDao()
                        .getMainCurrency();
                mItems.clear();
                String title = "";
                ScheduledTransactionDao scheduleDao = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getScheduledTransactionDao();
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
                        ((ScheduleHeader) header).Amount = ((ScheduleHeader) header).Amount.add(item.Transaction.getAmount());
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

        private void processCurrencyForAccount(MoneyWalletDatabase db, int accountId) {
            Currency currency = mCurrencies.get(accountId);
            if (currency == null) {
                currency = db.getCurrencyDao().getForAccount(accountId);
                mCurrencies.put(accountId, currency);
            }
        }

        private void processAccount(MoneyWalletDatabase db, int accountId) {
            String account = mAccounts.get(accountId);
            if (account == null) {
                account = db.getAccountDao().get(accountId).getName();
                mAccounts.put(accountId, account);
            }
        }

        private void processReceiver(MoneyWalletDatabase db, int receiverId) {
            String receiver = mReceivers.get(receiverId);
            if (receiver == null) {
                receiver = db.getReceiverDao().get(receiverId).getName();
                mReceivers.put(receiverId, receiver);
            }
        }

        private void processCategory(MoneyWalletDatabase db, int categoryId) {
            String category = mCategories.get(categoryId);
            if (category == null) {
                category = db.getCategoryDao().get(categoryId).getFullName();
                mCategories.put(categoryId, category);
            }
        }

        private void processProject(MoneyWalletDatabase db, int projectId) {
            String project = mProjects.get(projectId);
            if (project == null) {
                project = db.getProjectDao().get(projectId).getFullName();
                mProjects.put(projectId, project);
            }
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            if (mItems.get(position).IsHeader) {
                ScheduleItem item = mItems.get(position);
                ((ScheduledTransactionGroupHolder)holder).bind((ScheduleHeader)item, mMainCurrency);
            } else if (getContext() != null) {
                ScheduledTransaction transaction = mItems.get(position).Transaction;
                MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
                processCurrencyForAccount(db, transaction.getAccountId());
                processAccount(db, transaction.getAccountId());
                ScheduledTransaction otherTransaction = null;
                if (transaction.getOtherTransactionId() != null) {
                    otherTransaction = ((ScheduledTransferItem)mItems.get(position)).OtherTransaction;
                    processCurrencyForAccount(db, otherTransaction.getAccountId());
                    processAccount(db, otherTransaction.getAccountId());
                    if (otherTransaction.getProjectId() != null) {
                        processProject(db, otherTransaction.getProjectId());
                    }
                } else {
                    if (transaction.getReceiverId() != null) {
                        processReceiver(db, transaction.getReceiverId());
                    }
                    if (transaction.getCategoryId() != null) {
                        processCategory(db, transaction.getCategoryId());
                    }
                }
                if (transaction.getProjectId() != null) {
                    processProject(db, transaction.getProjectId());
                }
                if (transaction.getOtherTransactionId() == null) {
                    ((ScheduledTransactionHolder) holder).bind(transaction,
                            mCurrencies, mAccounts, mReceivers, mCategories, mProjects);
                } else {
                    ((ScheduledTransferHolder) holder).bind(transaction, otherTransaction,
                            mCurrencies, mAccounts, mProjects);
                }
                holder.itemView.setOnLongClickListener(v -> {
                    setPosition(position);
                    return false;
                });
            }
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            switch (viewType) {
                case 0:
                    return new ScheduledTransactionListFragment.ScheduledTransactionGroupHolder(layoutInflater, parent);
                case 2:
                    return new ScheduledTransactionListFragment.ScheduledTransferHolder(layoutInflater, parent);
                default:
                    return new ScheduledTransactionListFragment.ScheduledTransactionHolder(layoutInflater, parent);
            }
        }

        @Override
        public List<?> getAdapterData() {
            return mItems;
        }
    }

}
