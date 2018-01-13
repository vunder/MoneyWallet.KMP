package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class TransactionRecurringFragment extends TransactionFragmentBase {

    public static TransactionRecurringFragment newInstance(int transactionId) {
        TransactionRecurringFragment fragment = new TransactionRecurringFragment();
        Bundle args = new Bundle();
        args.putInt(TransactionFragment.ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
    }

    private int mTransactionId;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mTransactionId = getArguments().getInt(TransactionFragment.ARG_TRANSACTION_ID);
        }
        if (mTransactionId > 0) {
            MoneyWalletDatabase.getInstance(getContext().getApplicationContext()).getScheduledTransactionDao().get(mTransactionId);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction_recurring, container, false);

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public int saveTransaction(int transactionId) {
        return transactionId;
    }

}
