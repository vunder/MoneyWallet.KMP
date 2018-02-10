package ru.alexeystarchikov.moneywallet;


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

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.ScheduledTransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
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

    private RecyclerView mScheduledTransactionRecyclerView;
    private ScheduledTransactionListFragment.ScheduledTransactionAdapter mAdapter;

    public ScheduledTransactionListFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @return A new instance of fragment ScheduledTransactionListFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static ScheduledTransactionListFragment newInstance() {
        ScheduledTransactionListFragment fragment = new ScheduledTransactionListFragment();
        Bundle args = new Bundle();
//        args.putString(ARG_PARAM1, param1);
//        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
//            mParam1 = getArguments().getString(ARG_PARAM1);
//            mParam2 = getArguments().getString(ARG_PARAM2);
        }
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
        List<ScheduledTransaction> scheduledTransactions = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getScheduledTransactionDao()
                .getSchedule();
        mAdapter = new ScheduledTransactionListFragment.ScheduledTransactionAdapter(scheduledTransactions);
        StickyLayoutManager layoutManager = new StickyLayoutManager(getContext().getApplicationContext(), new StickyHeaderHandler() {
            @Override
            public List<?> getAdapterData() {
                return mAdapter.getAdapterData();
            }
        });
        layoutManager.elevateHeaders(true);
        mScheduledTransactionRecyclerView.setLayoutManager(layoutManager);
//        mScheduledTransactionRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mScheduledTransactionRecyclerView.setAdapter(mAdapter);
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
        int position = -1;
        try {
            position = mAdapter.getPosition();
        } catch (Exception e) {
            Log.d(TAG, e.getLocalizedMessage(), e);
            return super.onContextItemSelected(item);
        }
        ScheduledTransaction transaction = mAdapter.mItems.get(position).Transaction;
        switch (item.getItemId()) {
            case R.id.schedule_item_menu_edit:
                Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), transaction.getId());
                startActivity(scheduledTransactionIntent);
                return true;
            case R.id.schedule_item_menu_execute:
                Toast.makeText(getContext(), "Execute schedule #" + transaction.getAmount().toString(), Toast.LENGTH_SHORT).show();
                return true;
            case R.id.schedule_item_menu_edit_and_execute:
                Toast.makeText(getContext(), "Edit and execute schedule #" + transaction.getAmount().toString(), Toast.LENGTH_SHORT).show();
                return true;
            case R.id.schedule_item_menu_skip:
                Toast.makeText(getContext(), "Skip schedule #" + transaction.getAmount().toString(), Toast.LENGTH_SHORT).show();
                return true;
            case R.id.schedule_item_menu_postpone:
                Currency currency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                        .getCurrencyDao()
                        .getForAccount(transaction.getAccountId());
                SimpleDateFormat sdf = new SimpleDateFormat("dd.MM", Locale.getDefault());
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.schedule_skip_title)
                        .setMessage(String.format(getString(R.string.schedule_skip_message), sdf.format(transaction.getNextPayDate()), currency.amountToText(transaction.getAmount())))
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.schedule_postpone, null)
                        .show();
                return true;
            case R.id.schedule_item_menu_delete:
                Toast.makeText(getContext(), "Delete schedule #" + transaction.getAmount().toString(), Toast.LENGTH_SHORT).show();
                return true;
            case R.id.schedule_item_menu_duplicate:
                Toast.makeText(getContext(), "Duplicate schedule #" + transaction.getAmount().toString(), Toast.LENGTH_SHORT).show();
                return true;
        }
        return super.onContextItemSelected(item);
    }

    private class ScheduleItem {
        public ScheduledTransaction Transaction;
        protected boolean IsHeader;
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
            mTransaction = transaction;
            boolean once = mTransaction.getType() == ScheduleType.Once;
            mIconTextView.setImageResource(once ?
                    R.drawable.ic_insert_invitation_black_24dp :
                    R.drawable.ic_repeat_black_24dp
            );
            int year = DateTimeHelper.getYear(mTransaction.getNextPayDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(Integer.toString(year));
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
                mYearTextView.setText(Integer.toString(year));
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

        private List<ScheduleItem> mItems;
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
            mMainCurrency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getCurrencyDao()
                    .getMainCurrency();
            mItems = new ArrayList<>();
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
                    ((ScheduleHeader)header).Amount = ((ScheduleHeader)header).Amount.add(item.Transaction.getAmount());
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
                currency = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getCurrencyDao()
                        .getForAccount(accountId);
                mCurrencies.put(accountId, currency);
            }
        }

        private void processAccount(int accountId) {
            String account = mAccounts.get(accountId);
            if (account == null) {
                account = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getAccountDao()
                        .get(accountId)
                        .getName();
                mAccounts.put(accountId, account);
            }
        }

        private void processReceiver(int receiverId) {
            String receiver = mReceivers.get(receiverId);
            if (receiver == null) {
                receiver = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getReceiverDao()
                        .get(receiverId)
                        .getName();
                mReceivers.put(receiverId, receiver);
            }
        }

        private void processCategory(int categoryId) {
            String category = mCategories.get(categoryId);
            if (category == null) {
                category = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getCategoryDao()
                        .get(categoryId)
                        .getFullName();
                mCategories.put(categoryId, category);
            }
        }

        private void processProject(int projectId) {
            String project = mProjects.get(projectId);
            if (project == null) {
                project = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getProjectDao()
                        .get(projectId)
                        .getFullName();
                mProjects.put(projectId, project);
            }
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            if (mItems.get(position).IsHeader) {
                ScheduleItem item = mItems.get(position);
                ((ScheduledTransactionGroupHolder)holder).bind((ScheduleHeader)item, mMainCurrency);
            } else {
                ScheduledTransaction transaction = mItems.get(position).Transaction;
                processCurrencyForAccount(transaction.getAccountId());
                processAccount(transaction.getAccountId());
                ScheduledTransaction otherTransaction = null;
                if (transaction.getOtherTransactionId() != null) {
                    otherTransaction = MoneyWalletDatabase
                            .getInstance(getContext().getApplicationContext())
                            .getScheduledTransactionDao()
                            .get(transaction.getOtherTransactionId());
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
                    }
                }
                if (transaction.getProjectId() != null) {
                    processProject(transaction.getProjectId());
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
