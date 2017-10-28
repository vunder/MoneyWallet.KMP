package ru.alexeystarchikov.moneywallet;


import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.brandongogetap.stickyheaders.StickyLayoutManager;
import com.brandongogetap.stickyheaders.exposed.StickyHeader;
import com.brandongogetap.stickyheaders.exposed.StickyHeaderHandler;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;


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
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_scheduled_transactions, container, false);
        mScheduledTransactionRecyclerView = view.findViewById(R.id.scheduled_transaction_recycler_view);

        updateUI();

        return view;
    }

    private void updateUI() {
        List<ScheduledTransaction> scheduledTransactions = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getScheduledTransactionDao()
                .getAll();
        mAdapter = new ScheduledTransactionListFragment.ScheduledTransactionAdapter(scheduledTransactions);
        StickyLayoutManager layoutManager = new StickyLayoutManager(getContext().getApplicationContext(), mAdapter);
        layoutManager.elevateHeaders(true);
        mScheduledTransactionRecyclerView.setLayoutManager(layoutManager);
        mScheduledTransactionRecyclerView.setAdapter(mAdapter);
    }

    private class ScheduleItem {
        public ScheduledTransaction Transaction;
        public boolean IsHeader;
    }

    private class ScheduleHeader extends ScheduleItem implements StickyHeader {
        public String GroupTitle;
        public BigDecimal Amount;

        public ScheduleHeader(String title, BigDecimal amount) {
            GroupTitle = title;
            Amount = amount;
            IsHeader = true;
        }
    }

    private class ScheduledTransactionHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mDateTextView;
        private ScheduledTransaction mTransaction;

        public ScheduledTransactionHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_scheduled_transaction, parent, false));

            itemView.setOnClickListener(this);
            mDateTextView = (TextView)itemView.findViewById(R.id.schedule_date);
        }

        public void bind(ScheduledTransaction transaction) {
            mTransaction = transaction;
            mDateTextView.setText("id=" + mTransaction.getId());
        }

        @Override
        public void onClick(View view) {
            Toast.makeText(getActivity(),
                    /*mTransaction.getName() + */"Scheduled transaction clicked!", Toast.LENGTH_SHORT)
                    .show();
        }

    }

    private class ScheduledTransactionGroupHolder extends RecyclerView.ViewHolder {

        private TextView mTitleTextView;
        private TextView mAmountTextView;
        private ScheduleHeader mItem;

        public ScheduledTransactionGroupHolder(LayoutInflater inflater, ViewGroup parent) {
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
        private Currency mCurrency;

        private String getTitle(ScheduledTransaction transaction) {
            Calendar calendar = Calendar.getInstance();
            Date now = calendar.getTime();
            int dof = calendar.get(Calendar.DAY_OF_WEEK);
            int fdof = calendar.getActualMinimum(Calendar.DAY_OF_WEEK);
            int shift = 7 + (fdof - dof);
            while (shift > 7)
            {
                shift -= 7;
            }
            calendar.add(Calendar.DATE, shift);
            Date week = calendar.getTime();
            calendar.add(Calendar.DATE, -shift);
            calendar.add(Calendar.MONTH, 1);
            Calendar monthCalendar = Calendar.getInstance();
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

        public ScheduledTransactionAdapter(List<ScheduledTransaction> scheduledTransactions) {
            mCurrency = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getCurrencyDao()
                    .getMainCurrency();
            mItems = new ArrayList<>();
            String title = "";
            for (ScheduledTransaction transaction : scheduledTransactions) {
                String newTitle = getTitle(transaction);
                if (title.isEmpty() || !title.equals(newTitle)) {
                    title = newTitle;
                    ScheduleItem item = new ScheduleHeader(newTitle, BigDecimal.valueOf(0));
                    mItems.add(item);
                }
                ScheduleItem item = new ScheduleItem();
                item.Transaction = transaction;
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
            return mItems.get(position).IsHeader ? 1 : 0;
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            if (mItems.get(position).IsHeader) {
                ScheduleItem item = mItems.get(position);
                ((ScheduledTransactionGroupHolder)holder).bind((ScheduleHeader)item, mCurrency);
            } else {
                ScheduledTransaction transaction = mItems.get(position).Transaction;
                ((ScheduledTransactionHolder)holder).bind(transaction);
            }
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            if (viewType == 1)
                return new ScheduledTransactionListFragment.ScheduledTransactionGroupHolder(layoutInflater, parent);
            return new ScheduledTransactionListFragment.ScheduledTransactionHolder(layoutInflater, parent);
        }

        @Override
        public List<?> getAdapterData() {
            return mItems;
        }
    }

}
