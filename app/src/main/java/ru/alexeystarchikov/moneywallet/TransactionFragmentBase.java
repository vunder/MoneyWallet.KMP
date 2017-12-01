package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.v4.app.Fragment;

import ru.alexeystarchikov.moneywallet.Models.Transaction;

/**
 * Created by alexe on 29.11.2017.
 */

public abstract class TransactionFragmentBase extends Fragment {

    public TransactionFragmentBase() {
        // Required empty public constructor
    }

    public abstract boolean canSave();

    public abstract int saveTransaction(int transactionId);

}
