package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.design.widget.FloatingActionButton;
import android.support.design.widget.TextInputEditText;
import android.support.design.widget.TextInputLayout;
import android.support.v4.app.Fragment;
import android.support.v7.app.ActionBar;
import android.support.v7.app.AppCompatActivity;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Switch;

import java.util.Calendar;
import java.util.Locale;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link CurrencyFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class CurrencyFragment extends Fragment {

    private static final String ARG_CURRENCY_ID = "CURRENCY_ID";

    public CurrencyFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param currencyId currency database identity number.
     * @return A new instance of fragment CurrencyFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static CurrencyFragment newInstance(int currencyId) {
        Bundle args = new Bundle();
        args.putInt(ARG_CURRENCY_ID, currencyId);

        CurrencyFragment fragment = new CurrencyFragment();
        fragment.setArguments(args);
        return fragment;
    }

    private Currency currency;
    @Inject
    MoneyWalletDatabase database;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        int currencyId = 0;
        if (getArguments() != null) {
            currencyId = getArguments().getInt(ARG_CURRENCY_ID);
        }

        currency = currencyId > 0 ?
                database.getCurrencyDao().get(currencyId) :
                new Currency();

        getActivity().setTitle(currency.getId() > 0 ?
                R.string.currency_edit_title :
                R.string.currency_create_title);
    }

    private Unbinder unbinder;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    @BindView(R.id.currency_name)TextInputEditText nameEdit;
    @BindView(R.id.currency_iso_code)TextInputEditText isoCodeEdit;
    @BindView(R.id.currency_suffix)TextInputEditText suffixEdit;
    @BindView(R.id.currency_suffix_or_prefix)Switch suffixOfPrefixSwitch;
    @BindView(R.id.currency_digits)Spinner digitsSpinner;
    @BindView(R.id.currency_exchange_rate)TextInputEditText rateEdit;
    @BindView(R.id.floatingActionButton)FloatingActionButton saveButton;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_currency, container, false);

        if (getActivity() != null) {
            ActionBar actionbar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionbar != null) {
                actionbar.setDisplayHomeAsUpEnabled(true);
            }
        }

        unbinder = ButterKnife.bind(this, view);

        nameEdit.setText(currency.getName());
        compositeDisposable.add(RxTextView.textChanges(nameEdit).subscribe(currency::setName));

        isoCodeEdit.setText(currency.getISOCode());
        isoCodeEdit.setFilters(new InputFilter[] { new InputFilter.AllCaps() });
        compositeDisposable.add(RxTextView.textChanges(isoCodeEdit).subscribe(currency::setISOCode));

        suffixEdit.setText(currency.getSuffix());
        compositeDisposable.add(RxTextView.textChanges(isoCodeEdit).subscribe(currency::setSuffix));

        suffixOfPrefixSwitch.setText(R.string.currency_use_suffix);
        suffixOfPrefixSwitch.setChecked(currency.isPrefix());
        suffixOfPrefixSwitch.setOnCheckedChangeListener((compoundButton, b) -> {
            suffixOfPrefixSwitch.setText(b ? R.string.currency_use_prefix : R.string.currency_use_suffix);
            currency.setPrefix(b);
        });
        if (getContext() != null) {
            ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(getContext(),
                    R.array.currency_digits_values, android.R.layout.simple_spinner_item);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            digitsSpinner.setAdapter(adapter);
            digitsSpinner.setSelection(Math.max(0, currency.getDigits() - 1));
            digitsSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long id) {
                    switch (pos) {
                        case 0:
                            currency.setDigits(0);
                            break;
                        case 1:
                            currency.setDigits(2);
                            break;
                        case 2:
                            currency.setDigits(3);
                            break;
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            });
        }

        double currentRate = 1;
        if (currency.getId() > 0) {
            currentRate = database.getCurrencyDao().getRate(currency.getId()).getRate();
        }
        String format = "%." + Math.max(currency.getDigits(), 1) * 2 + "f";
        rateEdit.setText(String.format(Locale.getDefault(), format, currentRate));
        compositeDisposable.add(RxTextView.textChanges(rateEdit).subscribe(text -> {
            String error = String.format(getString(R.string.currency_save_error_parse_rate), text);
            try {
                rateEdit.setError(Double.parseDouble(text) > 0 ? null : error);
            } catch (NumberFormatException nfe) {
                rateEdit.setError(error);
            }
        }));

//        new CurrencyListService().currenciesList().subscribe(table -> {
//                Log.d("currencies", "" + table.currencyModelList.size());
//        },
//                error -> {
//            error.printStackTrace();
//                });

        compositeDisposable.add(RxView.clickEvents(saveButton).subscribe(o -> {
            nameEdit.setError(Utils.isEmpty(currency.getName()) ?
                    getString(R.string.currency_save_error_empty_name) :
                    null);
            isoCodeEdit.setError(Utils.isEmpty(currency.getISOCode()) ?
                    getString(R.string.currency_save_error_empty_iso_code) :
                    null);
            suffixEdit.setError(Utils.isEmpty(currency.getSuffix()) ?
                    getString(R.string.currency_save_error_empty_suffix) :
                    null);
            if (!currency.isValid())
                return;

            double rate;
            try {
                rate = Math.abs(Double.parseDouble(rateEdit.getText().toString()));
                rateEdit.setError(null);
            } catch (NumberFormatException nfe) {
                rateEdit.setError(String.format(getString(R.string.currency_save_error_parse_rate), rateEdit.getText().toString()));
                return;
            }

            if (rate == 0) {
                rate = 1;
            }
                
            if (currency.getId() <= 0) {
                //Creating new currency

                currency.setId((int) database.getCurrencyDao().add(currency));
                database.getCurrencyDao().add(
                        new CurrencyRate(Calendar.getInstance(Locale.getDefault()).getTime(), rate, currency)
                );
            } else {
                database.getCurrencyDao().update(currency);
                if (Math.abs(rate - currentRate) > 1e-6) {
                    database.getCurrencyDao().add(
                            new CurrencyRate(Calendar.getInstance(Locale.getDefault()).getTime(), rate, currency)
                    );
                }
            }

            getActivity().onBackPressed();
        }));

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

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
