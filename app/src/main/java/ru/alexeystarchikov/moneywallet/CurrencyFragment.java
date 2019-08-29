package ru.alexeystarchikov.moneywallet;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Toast;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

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
import butterknife.OnTouch;
import butterknife.Unbinder;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.CurrencyRate;
import ru.alexeystarchikov.moneywallet.Services.CurrencyListService;

public class CurrencyFragment extends Fragment {

    private static final String ARG_CURRENCY_ID = "CURRENCY_ID";
    private static final String FIELD_RATE_CHANGED = "RATE_CHANGED";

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

    @Inject
    MoneyWalletDatabase mDatabase;
    private Currency mCurrency;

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

        mCurrency = currencyId > 0 ?
                mDatabase.getCurrencyDao().get(currencyId) :
                new Currency();

        getActivity().setTitle(mCurrency.getId() > 0 ?
                R.string.currency_edit_title :
                R.string.currency_create_title);

//        new CurrencyListService().currenciesList().subscribe(x -> {
//            Log.d("CurrencyFragment", "res=" + x.size());
//        });
//        new CurrencyListService().getRate("USD", "RUB").subscribe(x -> {
//            Log.d("CurrencyFragment", "rate=" + x);
//        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putBoolean(FIELD_RATE_CHANGED, rateChanged);
    }

    private Unbinder unbinder;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private boolean rateChanged = false;
    @BindView(R.id.currency_name)
    AutoCompleteTextView nameEdit;
    @BindView(R.id.currency_iso_code)
    AutoCompleteTextView isoCodeEdit;
    @BindView(R.id.currency_suffix)
    TextInputEditText suffixEdit;
    @BindView(R.id.currency_suffix_or_prefix)
    Switch suffixOfPrefixSwitch;
    @BindView(R.id.currency_digits)
    Spinner digitsSpinner;
    @BindView(R.id.currency_exchange_rate)
    TextInputEditText rateEdit;
    @BindView(R.id.currency_exchange_rate_layout)
    TextInputLayout rateLayout;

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

        nameEdit.setText(mCurrency.getName());
        nameEdit.setOnItemClickListener((parent, subview, position, id) -> {
            Object itemObject = parent.getItemAtPosition(position);
            if (itemObject instanceof CurrencyListService.CurrencyModel) {
                CurrencyListService.CurrencyModel model = (CurrencyListService.CurrencyModel) itemObject;
                nameEdit.setText(model.Name);
                isoCodeEdit.setText(model.Code);
                suffixEdit.setText(model.Suffix);
            }
        });
        isoCodeEdit.setOnItemClickListener(nameEdit.getOnItemClickListener());

        isoCodeEdit.setText(mCurrency.getISOCode());
        isoCodeEdit.setFilters(new InputFilter[]{new InputFilter.AllCaps()});

        compositeDisposable.add(
                new CurrencyListService().currenciesList().observeOn(AndroidSchedulers.mainThread()).subscribe(list -> {
                            nameEdit.setAdapter(new CurrencyAdapter(getActivity(), R.layout.list_item_currency_adapter_name, list, c -> c.Name));
                            isoCodeEdit.setAdapter(new CurrencyAdapter(getActivity(), R.layout.list_item_currency_adapter_iso_code, list, c -> c.Code));
                        },
                        error -> {
                            Toast.makeText(getContext(), "Error while getting list of currencies", Toast.LENGTH_LONG).show();
                        })
        );

        suffixEdit.setText(mCurrency.getSuffix());

        suffixOfPrefixSwitch.setText(R.string.currency_use_suffix);
        suffixOfPrefixSwitch.setChecked(mCurrency.isPrefix());

        if (getContext() != null) {
            ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(getContext(),
                    R.array.currency_digits_values, android.R.layout.simple_spinner_item);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            digitsSpinner.setAdapter(adapter);
            digitsSpinner.setSelection(Math.max(0, mCurrency.getDigits() - 1));
        }

        double currentRate;
        CurrencyRate model = mDatabase.getCurrencyDao().getRate(mCurrency.getId());
        currentRate = model != null ? model.getRate() : 1;
        double multiplier = Math.pow(10, Math.max(mCurrency.getDigits(), 1) * 2);
        rateEdit.setText(Double.toString(Math.round(currentRate * multiplier) / multiplier));
        //Resetting initial state
        rateChanged = false;

//        new CurrencyListService().currenciesList().subscribe(table -> {
//                Log.d("currencies", "" + table.currencyModelList.size());
//        },
//                error -> {
//            error.printStackTrace();
//                });

        if (savedInstanceState != null) {
            rateChanged = savedInstanceState.getBoolean(FIELD_RATE_CHANGED, false);
        }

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

    @OnTouch(R.id.currency_exchange_rate)
    boolean rateTouch(View v, MotionEvent motionEvent) {
//                final int DRAWABLE_LEFT = 0;
//                final int DRAWABLE_TOP = 1;
        final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;

        final Drawable[] drawables = rateEdit.getCompoundDrawables();
        if (!StringUtils.isEmpty(mCurrency.getISOCode()) && !mCurrency.isMain() &&
                drawables.length > 0 && motionEvent.getAction() == MotionEvent.ACTION_UP) {
            if (motionEvent.getX() >= (rateEdit.getWidth() - drawables[DRAWABLE_RIGHT].getBounds().width())) {
                Currency main = mDatabase.getCurrencyDao().getMainCurrency();
                compositeDisposable.add(
                        new CurrencyListService()
                                .getRate(mCurrency.getISOCode(), main.getISOCode())
                                .observeOn(AndroidSchedulers.mainThread())
                                .subscribe(
                                        rateInfo -> {
                                            double multiplier = Math.pow(10, Math.max(mCurrency.getDigits(), 1) * 2);
                                            if (rateInfo != null) {
                                                rateEdit.setText(Double.toString(Math.round(rateInfo.Rate * multiplier) / multiplier));
                                            } else {
                                                Toast.makeText(getContext(), "Rate for " + mCurrency.getISOCode() + " not found", Toast.LENGTH_LONG).show();
                                            }
                                        },
                                        error -> {
                                            Toast.makeText(getContext(), "Error while getting currency rate", Toast.LENGTH_LONG).show();
                                        }
                                ));
                return true;
            } else {
                return v.performClick();
            }
        }
        return false;
    }

    @OnTextChanged(R.id.currency_name)
    void nameChanged(java.lang.CharSequence text) {
        mCurrency.setName(text.toString());
    }

    @OnTextChanged(R.id.currency_iso_code)
    void isoCodeChanged(java.lang.CharSequence text) {
        mCurrency.setISOCode(text.toString());
    }

    @OnTextChanged(R.id.currency_suffix)
    void suffixChanged(java.lang.CharSequence text) {
        mCurrency.setSuffix(text.toString());
    }

    @OnCheckedChanged(R.id.currency_suffix_or_prefix)
    void suffixOrPrefixChanged(boolean checked) {
        suffixOfPrefixSwitch.setText(checked ? R.string.currency_use_prefix : R.string.currency_use_suffix);
        mCurrency.setPrefix(checked);
    }

    @OnItemSelected(R.id.currency_digits)
    void digitsChanged(int position) {
        switch (position) {
            case 0:
                mCurrency.setDigits(0);
                break;
            case 1:
                mCurrency.setDigits(2);
                break;
            case 2:
                mCurrency.setDigits(3);
                break;
        }
    }

    @OnTextChanged(R.id.currency_exchange_rate)
    void rateChanged(java.lang.CharSequence text) {
        String error = String.format(getString(R.string.currency_save_error_parse_rate), text);
        try {
            rateChanged = true;
            rateEdit.setError(Double.parseDouble(text.toString()) > 0 ? null : error);
        } catch (NumberFormatException nfe) {
            rateChanged = false;
            rateEdit.setError(error);
        }
    }

    @OnClick(R.id.floatingActionButton)
    void saveCurrency() {
        nameEdit.setError(StringUtils.isEmpty(mCurrency.getName()) ?
                getString(R.string.currency_save_error_empty_name) :
                null);
        isoCodeEdit.setError(StringUtils.isEmpty(mCurrency.getISOCode()) ?
                getString(R.string.currency_save_error_empty_iso_code) :
                null);
        suffixEdit.setError(StringUtils.isEmpty(mCurrency.getSuffix()) ?
                getString(R.string.currency_save_error_empty_suffix) :
                null);
        if (!mCurrency.isValid())
            return;

        String rateText = rateEdit.getText() != null
                ? rateEdit.getText().toString()
                : "";
        double rate;
        try {
            rate = Math.abs(Double.parseDouble(rateText));
            rateEdit.setError(null);
        } catch (NumberFormatException nfe) {
            rateEdit.setError(String.format(getString(R.string.currency_save_error_parse_rate), rateText));
            return;
        }

        if (rate == 0) {
            rate = 1;
        }

        if (mCurrency.getId() <= 0) {
            //Creating new mCurrency

            mCurrency.setId((int) mDatabase.getCurrencyDao().add(mCurrency));

            mDatabase.getCurrencyDao().add(
                    new CurrencyRate(Calendar.getInstance(Locale.getDefault()).getTime(), rate, mCurrency)
            );
        } else {
            if (rateChanged) {
                mDatabase.getCurrencyDao().add(
                        new CurrencyRate(Calendar.getInstance(Locale.getDefault()).getTime(), rate, mCurrency)
                );
            }
            mDatabase.getCurrencyDao().update(mCurrency);
        }

        if (getActivity() != null) {
            getActivity().onBackPressed();
        }
    }

}
