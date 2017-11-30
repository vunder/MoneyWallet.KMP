package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;


public class TransactionSplitsFragment extends TransactionFragmentBase {

    public interface TransactionListener {
        void onHasSplits(boolean hasSplits);
    }

    private TransactionListener mTransactionListener;

    public void setTransactionListener(TransactionListener listener) {
        mTransactionListener = listener;
    }

    public static TransactionSplitsFragment newInstance(int transactionId) {
        TransactionSplitsFragment fragment = new TransactionSplitsFragment();
        Bundle args = new Bundle();
        args.putInt(TransactionFragment.ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction_splits, container, false);

        return view;
    }

    @Override
    public void saveTransaction() {

    }
}
