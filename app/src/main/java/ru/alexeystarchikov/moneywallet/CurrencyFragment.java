package ru.alexeystarchikov.moneywallet;


import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;

import ru.alexeystarchikov.moneywallet.Dao.CurrencyDao;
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
    private EditText mName;
    private EditText mCode;
    private EditText mSuffix;
    private Switch mPreffixOrSuffix;
    private Spinner mDigits;
    private EditText mExchangeRate;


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
        if (getArguments() != null) {
            int currencyId = getArguments().getInt(ARG_CURRENCY_ID);
            mCurrency = MoneyWalletDatabase
                    .getInstance(getContext().getApplicationContext())
                    .getCurrencyDao()
                    .get(currencyId);
            getActivity().setTitle(mCurrency.getName());
        } else {
            mCurrency = new Currency();
            getActivity().setTitle(R.string.currency_title_new_currency);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_currency, container, false);

        mName = view.findViewById(R.id.currency_name);
        mName.setText(mCurrency.getName());
        mCode = view.findViewById(R.id.currency_iso_code);
        mCode.setText(mCurrency.getISOCode());
        mSuffix = view.findViewById(R.id.currency_suffix);
        mSuffix.setText(mCurrency.getSuffix());
        mPreffixOrSuffix = view.findViewById(R.id.currency_suffix_or_prefix);
        mPreffixOrSuffix.setText(R.string.currency_use_suffix);
        mPreffixOrSuffix.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                mPreffixOrSuffix.setText(b ? R.string.currency_use_prefix : R.string.currency_use_suffix);
            }
        });
        mPreffixOrSuffix.setChecked(mCurrency.isPrefix());
        mDigits = view.findViewById(R.id.currency_digits);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(getActivity(),
                R.array.currency_digits_values, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mDigits.setAdapter(adapter);
        mDigits.setSelection(Math.max(0, mCurrency.getDigits() - 1));
        mDigits.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long l) {

            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
        });
        mExchangeRate = view.findViewById(R.id.currency_exchange_rate);

        return view;
    }

}
