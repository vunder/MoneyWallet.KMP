package ru.alexeystarchikov.moneywallet;

import android.arch.lifecycle.ViewModelProvider;
import android.arch.lifecycle.ViewModelProviders;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.design.widget.TextInputEditText;
import android.support.v4.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.math.BigDecimal;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.ViewModels.LoanCalculatorViewModel;

public class LoanCalculatorOptionsFragment extends Fragment {

    @Inject ViewModelProvider.Factory viewModelFactory;
    @Inject MoneyWalletDatabase database;
    private LoanCalculatorViewModel viewModel;
    private Unbinder unbinder;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        viewModel = ViewModelProviders.of(getActivity(), viewModelFactory).get(LoanCalculatorViewModel.class);
    }

    @BindView(R.id.loan_amount)TextInputEditText amountText;
    @BindView(R.id.loan_months)TextInputEditText monthsText;
    @BindView(R.id.loan_percent)TextInputEditText percentText;
    @BindView(R.id.loan_payment)TextView paymentText;
    @BindView(R.id.loan_price)TextView priceText;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_loan_calculator_options, container, false);
        unbinder = ButterKnife.bind(this, view);

        compositeDisposable.add(RxTextView.textChanges(amountText).subscribe(text -> {
            try {
                viewModel.setLoadAmount(Double.parseDouble(text));
            } catch (NumberFormatException exception) {
                //do nothing
            }
        }));
        compositeDisposable.add(RxTextView.textChanges(monthsText).subscribe(text -> {
            try {
                viewModel.setMonths(Integer.parseInt(text));
            } catch (NumberFormatException exception) {
                //do nothing
            }
        }));
        compositeDisposable.add(RxTextView.textChanges(percentText).subscribe(text -> {
            try {
                viewModel.setYearlyPercent(Double.parseDouble(text));
            } catch (NumberFormatException exception) {
                //do nothing
            }
        }));
        viewModel.payment().observe(this, payment -> {
            if (payment != null) {
                Currency currency = database.getCurrencyDao().getMainCurrency();
                paymentText.setText(currency.amountToText(BigDecimal.valueOf(payment)));
            }
        });
        viewModel.price().observe(this, price -> {
            if (price != null) {
                Currency currency = database.getCurrencyDao().getMainCurrency();
                priceText.setText(currency.amountToText(BigDecimal.valueOf(price)));
            }
        });

        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        compositeDisposable.dispose();
        super.onDestroy();
    }

}
