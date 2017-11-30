package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.v4.app.Fragment;

/**
 * Created by alexe on 29.11.2017.
 */

public abstract class TransactionFragmentBase extends Fragment {

    public TransactionFragmentBase() {
        // Required empty public constructor
    }

    public abstract void saveTransaction();

}
