package ru.alexeystarchikov.moneywallet;


import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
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
    public static ScheduledTransactionListFragment newInstance(String param1, String param2) {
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
        mScheduledTransactionRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));

        updateUI();

        return view;
    }

    private void updateUI() {
        List<ScheduledTransaction> scheduledTransactions = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getScheduledTransactionDao()
                .getAll();
        mAdapter = new ScheduledTransactionListFragment.ScheduledTransactionAdapter(scheduledTransactions);
        mScheduledTransactionRecyclerView.setAdapter(mAdapter);
    }

    private class ScheduledTransactionHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        private TextView mISOCodeTextView;
        private TextView mIsMainCurrencyTextView;
        private ScheduledTransaction mTransaction;

        public ScheduledTransactionHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_scheduled_transaction, parent, false));

            itemView.setOnClickListener(this);
//            mNameTextView = (TextView)itemView.findViewById(R.id.currency_name);
//            mISOCodeTextView = (TextView)itemView.findViewById(R.id.currency_isocode);
//            mIsMainCurrencyTextView = (TextView)itemView.findViewById(R.id.currency_maincurrency);
        }

        public void bind(ScheduledTransaction transaction) {
            mTransaction = transaction;
//            mNameTextView.setText(mTransaction.getName());
//            mISOCodeTextView.setText(mTransaction.getISOCode());
//            mIsMainCurrencyTextView.setVisibility(mTransaction.isMain() ? View.VISIBLE : View.GONE);
        }

        @Override
        public void onClick(View view) {
            Toast.makeText(getActivity(),
                    /*mTransaction.getName() + */"Scheduled transaction clicked!", Toast.LENGTH_SHORT)
                    .show();
        }

    }

    private class ScheduledTransactionGroupHolder extends RecyclerView.ViewHolder {

        private TextView mNameTextView;
        private TextView mISOCodeTextView;
        private TextView mIsMainCurrencyTextView;
        private ScheduledTransaction mTransaction;

        public ScheduledTransactionGroupHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_scheduled_transaction_group, parent, false));

//            mNameTextView = (TextView)itemView.findViewById(R.id.currency_name);
//            mISOCodeTextView = (TextView)itemView.findViewById(R.id.currency_isocode);
//            mIsMainCurrencyTextView = (TextView)itemView.findViewById(R.id.currency_maincurrency);
        }

        public void bind(ScheduledTransaction transaction) {
            mTransaction = transaction;
//            mNameTextView.setText(mTransaction.getName());
//            mISOCodeTextView.setText(mTransaction.getISOCode());
//            mIsMainCurrencyTextView.setVisibility(mTransaction.isMain() ? View.VISIBLE : View.GONE);
        }

    }

    private class ScheduledTransactionAdapter extends RecyclerView.Adapter<ScheduledTransactionListFragment.ScheduledTransactionHolder> {

        private List<ScheduledTransaction> mTransactions;

        public ScheduledTransactionAdapter(List<ScheduledTransaction> scheduledTransactions) {
            mTransactions = scheduledTransactions;
        }

        @Override
        public int getItemCount() {
            return mTransactions.size();
        }

        @Override
        public void onBindViewHolder(ScheduledTransactionListFragment.ScheduledTransactionHolder holder, int position) {
            ScheduledTransaction transaction = mTransactions.get(position);
            holder.bind(transaction);
        }

        @Override
        public ScheduledTransactionListFragment.ScheduledTransactionHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new ScheduledTransactionListFragment.ScheduledTransactionHolder(layoutInflater, parent);
        }

    }

}
