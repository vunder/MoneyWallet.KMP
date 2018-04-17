package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.v4.app.Fragment;
import android.support.v7.app.ActionBar;
import android.support.v7.app.AppCompatActivity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link CurrencyFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class CurrencyFragment extends Fragment {

    private static final String ARG_CURRENCY_ID = "CURRENCY_ID";

    private Currency mCurrency;
    @Inject
    MoneyWalletDatabase mDatabase;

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

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        if (getActivity() != null && getContext() != null) {
            if (getArguments() != null) {
                int currencyId = getArguments().getInt(ARG_CURRENCY_ID);
                mCurrency = mDatabase.getCurrencyDao().get(currencyId);
                getActivity().setTitle(mCurrency.getName());
            } else {
                mCurrency = new Currency();
                getActivity().setTitle(R.string.currency_title_new_currency);
            }
        }
        if (mCurrency.getId() > 0) {
            getActivity().setTitle(R.string.currency_edit_title);
        } else {
            getActivity().setTitle(R.string.currency_create_title);
        }

    }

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
        EditText nameEditText = view.findViewById(R.id.currency_name);
        nameEditText.setText(mCurrency.getName());
        EditText codeEditText = view.findViewById(R.id.currency_iso_code);
        codeEditText.setText(mCurrency.getISOCode());
        EditText suffixEditText = view.findViewById(R.id.currency_suffix);
        suffixEditText.setText(mCurrency.getSuffix());
        Switch preffixOrSuffixSwitch = view.findViewById(R.id.currency_suffix_or_prefix);
        preffixOrSuffixSwitch.setText(R.string.currency_use_suffix);
        preffixOrSuffixSwitch.setOnCheckedChangeListener((compoundButton, b) -> preffixOrSuffixSwitch.setText(b ? R.string.currency_use_prefix : R.string.currency_use_suffix));
        preffixOrSuffixSwitch.setChecked(mCurrency.isPrefix());
        if (getContext() != null) {
            Spinner digitsSpinner = view.findViewById(R.id.currency_digits);
            ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(getContext(),
                    R.array.currency_digits_values, android.R.layout.simple_spinner_item);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            digitsSpinner.setAdapter(adapter);
            digitsSpinner.setSelection(Math.max(0, mCurrency.getDigits() - 1));
            digitsSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long id) {

                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            });
        }
        //EditText exchangeRateEditText = view.findViewById(R.id.currency_exchange_rate);

        return view;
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
