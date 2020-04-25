package ru.alexeystarchikov.moneywallet.Accounts;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.math.BigDecimal;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountEditViewModel;
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper;

public class DebitCardAccountEditFragment extends Fragment {
    @Inject
    ViewModelProvider.Factory viewModelFactory;
    @BindView(R.id.account_overdraft)
    Button overdraftButton;
    private AccountEditViewModel viewModel;
    private Unbinder unbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(AccountEditViewModel.class);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account_edit_debit_card, container, false);
        unbinder = ButterKnife.bind(this, view);
        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.additionalInfo().observe(getViewLifecycleOwner(), info -> {
            BigDecimal overdraft = AccountHelper.getValue(info, Account.OVERDRAFT_INFO, BigDecimal.ZERO);
            overdraftButton.setText(viewModel.getCurrency().amountToText(overdraft));
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @OnClick(R.id.account_overdraft)
    void overdraftClick() {
        if (getActivity() == null)
            return;

        BigDecimal overdraft = viewModel.getAdditionalValue(Account.OVERDRAFT_INFO, BigDecimal.ZERO);
        AmountDialogFragment dialog = AmountDialogFragment.newInstance(overdraft, viewModel.getCurrency(), false);
        dialog.setAmountDialogListener(amount -> viewModel.setAdditionalValue(Account.OVERDRAFT_INFO, amount));
        dialog.show(getActivity().getSupportFragmentManager(), "OverdraftValueEditDialog");
    }
}
