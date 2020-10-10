package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;

import java.math.BigDecimal;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.ViewModels.LoanCalculatorViewModel;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class LoanCalculatorOptionsFragment extends Fragment {

    @Inject ViewModelProvider.Factory viewModelFactory;
    @Inject MoneyWalletDatabase database;

    @BindView(R.id.loan_amount)TextInputEditText amountText;
    @BindView(R.id.loan_months)TextInputEditText monthsText;
    @BindView(R.id.loan_percent)TextInputEditText percentText;
    @BindView(R.id.loan_payment)TextView paymentText;
    @BindView(R.id.loan_price)TextView priceText;


    private LoanCalculatorViewModel viewModel;
    private Unbinder unbinder;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(LoanCalculatorViewModel.class);
        }
    }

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

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel.payment().observe(getViewLifecycleOwner(), payment -> {
            if (payment != null) {
                Currency currency = database.getCurrencyDao().getMainCurrency();
                if (currency != null) {
                    if (getContext() != null) {
                        boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                        currency.setPreserveDecimals(preserveDecimals);
                    }
                    paymentText.setText(currency.amountToText(BigDecimal.valueOf(payment)));
                }
            }
        });
        viewModel.price().observe(getViewLifecycleOwner(), price -> {
            if (price != null) {
                Currency currency = database.getCurrencyDao().getMainCurrency();
                if (currency != null) {
                    priceText.setText(currency.amountToText(BigDecimal.valueOf(price)));
                }
            }
        });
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
