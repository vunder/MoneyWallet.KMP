package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Switch;

import com.google.android.material.textfield.TextInputEditText;

import java.util.Calendar;
import java.util.Locale;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnClick;
import butterknife.OnItemSelected;
import butterknife.OnTextChanged;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;

public class CurrencyFragment extends Fragment {

    private static final String ARG_CURRENCY_ID = "CURRENCY_ID";

    public CurrencyFragment() {
        // Required empty public constructor
    }

    public static CurrencyFragment newInstance(int currencyId) {
        Bundle args = new Bundle();
        args.putInt(ARG_CURRENCY_ID, currencyId);

        CurrencyFragment fragment = new CurrencyFragment();
        fragment.setArguments(args);
        return fragment;
    }

    private Currency currency;
    @Inject
    MoneyWalletDatabase mDatabase;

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
                mDatabase.getCurrencyDao().get(currencyId) :
                new Currency();

        getActivity().setTitle(currency.getId() > 0 ?
                R.string.currency_edit_title :
                R.string.currency_create_title);

//        new CurrencyListService().currenciesList().subscribe(x -> {
//            Log.d("CurrencyFragment", "res=" + x.size());
//        });
//        new CurrencyListService().getRate("USD", "RUB").subscribe(x -> {
//            Log.d("CurrencyFragment", "rate=" + x);
//        });
    }

    private Unbinder unbinder;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    @BindView(R.id.currency_name)TextInputEditText nameEdit;
    @BindView(R.id.currency_iso_code)TextInputEditText isoCodeEdit;
    @BindView(R.id.currency_suffix)TextInputEditText suffixEdit;
    @BindView(R.id.currency_suffix_or_prefix)Switch suffixOfPrefixSwitch;
    @BindView(R.id.currency_digits)Spinner digitsSpinner;
    @BindView(R.id.currency_exchange_rate)TextInputEditText rateEdit;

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

        isoCodeEdit.setText(currency.getISOCode());
        isoCodeEdit.setFilters(new InputFilter[] { new InputFilter.AllCaps() });

        suffixEdit.setText(currency.getSuffix());

        suffixOfPrefixSwitch.setText(R.string.currency_use_suffix);
        suffixOfPrefixSwitch.setChecked(currency.isPrefix());

        if (getContext() != null) {
            ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(getContext(),
                    R.array.currency_digits_values, android.R.layout.simple_spinner_item);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            digitsSpinner.setAdapter(adapter);
            digitsSpinner.setSelection(Math.max(0, currency.getDigits() - 1));
        }

        double currentRate = 1;
        if (currency.getId() > 0) {
            CurrencyRate model = mDatabase.getCurrencyDao().getRate(currency.getId());
            currentRate = model != null ? model.getRate() : 1;
        }
        String format = "%." + Math.max(currency.getDigits(), 1) * 2 + "f";
        rateEdit.setText(String.format(Locale.getDefault(), format, currentRate));

//        new CurrencyListService().currenciesList().subscribe(table -> {
//                Log.d("currencies", "" + table.currencyModelList.size());
//        },
//                error -> {
//            error.printStackTrace();
//                });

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

    @OnTextChanged(R.id.currency_name)
    void nameChanged(java.lang.CharSequence text) {
        currency.setName(text.toString());
    }

    @OnTextChanged(R.id.currency_iso_code)
    void isoCodeChanged(java.lang.CharSequence text) {
        currency.setISOCode(text.toString());
    }

    @OnTextChanged(R.id.currency_suffix)
    void suffixChanged(java.lang.CharSequence text) {
        currency.setSuffix(text.toString());
    }

    @OnCheckedChanged(R.id.currency_suffix_or_prefix)
    void suffixOrPrefixChanged(boolean checked) {
        suffixOfPrefixSwitch.setText(checked ? R.string.currency_use_prefix : R.string.currency_use_suffix);
        currency.setPrefix(checked);
    }

    @OnItemSelected(R.id.currency_digits)
    void digitsChanged(int position) {
        switch (position) {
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

    @OnTextChanged(R.id.currency_exchange_rate)
    void rateChanged(java.lang.CharSequence text) {
        String error = String.format(getString(R.string.currency_save_error_parse_rate), text);
        try {
            rateEdit.setError(Double.parseDouble(text.toString()) > 0 ? null : error);
        } catch (NumberFormatException nfe) {
            rateEdit.setError(error);
        }
    }

    @OnClick(R.id.floatingActionButton)
    void saveCurrency() {
		nameEdit.setError(StringUtils.isEmpty(currency.getName()) ?
				getString(R.string.currency_save_error_empty_name) :
				null);
		isoCodeEdit.setError(StringUtils.isEmpty(currency.getISOCode()) ?
				getString(R.string.currency_save_error_empty_iso_code) :
				null);
		suffixEdit.setError(StringUtils.isEmpty(currency.getSuffix()) ?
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

			currency.setId((int) mDatabase.getCurrencyDao().add(currency));
			mDatabase.getCurrencyDao().add(
					new CurrencyRate(Calendar.getInstance(Locale.getDefault()).getTime(), rate, currency)
			);
		} else {
			mDatabase.getCurrencyDao().update(currency);
			CurrencyRate model = mDatabase.getCurrencyDao().getRate(currency.getId());
			double actualRate = model != null ? model.getRate() : 0;
			if (Math.abs(rate - actualRate) > 1e-6) {
				mDatabase.getCurrencyDao().add(
						new CurrencyRate(Calendar.getInstance(Locale.getDefault()).getTime(), rate, currency)
				);
			}
		}

		if (getActivity() != null) {
            getActivity().onBackPressed();
        }
    }

}
