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
import java.util.Locale;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountEditViewModel;
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper;

public class BankAccountEditFragment extends Fragment {
    @Inject
    ViewModelProvider.Factory viewModelFactory;
    @BindView(R.id.account_interest_rate)
    Button interestRateButton;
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
        View view = inflater.inflate(R.layout.fragment_account_edit_bank_account, container, false);
        unbinder = ButterKnife.bind(this, view);
        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        viewModel.additionalInfo().observe(getViewLifecycleOwner(), info -> {
            double interestRate = AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0d);
            interestRateButton.setText(String.format(Locale.getDefault(), "%." + viewModel.getCurrency().getDigits() + "f%%", interestRate));
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @OnClick(R.id.account_interest_rate)
    void interestRateClick() {
        if (getActivity() == null)
            return;

        double interestRate = viewModel.getAdditionalValue(Account.INTEREST_RATE_INFO, 0d);
        AmountDialogFragment dialog = AmountDialogFragment.newInstance(BigDecimal.valueOf(interestRate), viewModel.getCurrency(), false);
        dialog.setAmountDialogListener(amount -> viewModel.setAdditionalValue(Account.INTEREST_RATE_INFO, amount.abs().doubleValue()));
        dialog.show(getActivity().getSupportFragmentManager(), "InterestRateValueEditDialog");
    }
}
