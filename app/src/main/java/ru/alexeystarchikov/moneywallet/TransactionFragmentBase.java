package ru.alexeystarchikov.moneywallet;

import android.support.v4.app.Fragment;

public abstract class TransactionFragmentBase extends Fragment {

    public TransactionFragmentBase() {
        // Required empty public constructor
    }

    public abstract boolean canSave();

    public abstract int saveTransaction(int transactionId);

}
