package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import androidx.annotation.Nullable;

import javax.inject.Inject;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;

public abstract class TransactionFragmentBase extends Fragment {

    public TransactionFragmentBase() {
        // Required empty public constructor
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;

    protected TransactionEditViewModel mViewModel;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            if (mViewModelFactory != null) {
                mViewModel = new ViewModelProvider(getActivity(), mViewModelFactory).get(TransactionEditViewModel.class);
            } else {
                mViewModel = new ViewModelProvider(getActivity()).get(TransactionEditViewModel.class);
            }
        }
    }
}
