package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import androidx.annotation.Nullable;

import javax.inject.Inject;

import androidx.fragment.app.Fragment;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public abstract class TransactionFragmentBase extends Fragment {

    public TransactionFragmentBase() {
        // Required empty public constructor
    }

    @Inject
    MoneyWalletDatabase mDatabase;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    public abstract boolean canSave();

    public abstract int saveTransaction(int transactionId);

}
