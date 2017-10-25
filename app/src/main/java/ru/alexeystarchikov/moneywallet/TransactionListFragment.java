package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Models.Transaction;

/**
 * Created by alexe on 25.08.2017.
 */

public class TransactionListFragment extends Fragment {

    private static final String ARG_REVIEW_TYPE = TransactionListFragment.class.getName() + ".REVIEW_TYPE";

    private int mReviewType;
    private RecyclerView mTransactionRecyclerView;
    private TransactionListFragment.TransactionAdapter mAdapter;

    public static TransactionListFragment newInstance(int reviewType) {
        TransactionListFragment fragment = new TransactionListFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_REVIEW_TYPE, reviewType);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mReviewType = getArguments().getInt(ARG_REVIEW_TYPE);
        } else {
            mReviewType = 0;
        }
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction_list, container, false);
        mTransactionRecyclerView = view.findViewById(R.id.transaction_recycler_view);
        mTransactionRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));

        updateUI();

        return view;
    }

    private void updateUI() {
//        CurrencyList currencyList = CurrencyList.get(getActivity());
//        List<Transaction> currencies = currencyList.getItems();
        mAdapter = new TransactionAdapter(null);
        mTransactionRecyclerView.setAdapter(mAdapter);
    }

    private class TransactionHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private TextView mNameTextView;
        private TextView mISOCodeTextView;
        private TextView mIsMainCurrencyTextView;
        private Transaction mTransaction;

        public TransactionHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_transaction, parent, false));

            itemView.setOnClickListener(this);
            mNameTextView = (TextView)itemView.findViewById(R.id.currency_name);
            mISOCodeTextView = (TextView)itemView.findViewById(R.id.currency_isocode);
            mIsMainCurrencyTextView = (TextView)itemView.findViewById(R.id.currency_maincurrency);
        }

        public void bind(Transaction transaction) {
            mTransaction = transaction;
//            mNameTextView.setText(mTransaction.getName());
//            mISOCodeTextView.setText(mTransaction.getISOCode());
//            mIsMainCurrencyTextView.setVisibility(mTransaction.isMain() ? View.VISIBLE : View.GONE);
        }

        @Override
        public void onClick(View view) {
            Toast.makeText(getActivity(),
                    /*mTransaction.getName() + */"Transaction clicked!", Toast.LENGTH_SHORT)
                    .show();
        }

    }

    private class TransactionAdapter extends RecyclerView.Adapter<TransactionHolder> {

        private List<Transaction> mTransactions;

        public TransactionAdapter(List<Transaction> transactions) {
            mTransactions = transactions;
        }

        @Override
        public int getItemCount() {
            return mTransactions.size();
        }

        @Override
        public void onBindViewHolder(TransactionHolder holder, int position) {
            Transaction transaction = mTransactions.get(position);
            holder.bind(transaction);
        }

        @Override
        public TransactionHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new TransactionHolder(layoutInflater, parent);
        }

    }

}
