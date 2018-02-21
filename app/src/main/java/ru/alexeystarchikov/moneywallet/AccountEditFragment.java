package ru.alexeystarchikov.moneywallet;


import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.design.widget.TextInputEditText;
import android.support.design.widget.TextInputLayout;
import android.support.v4.app.Fragment;
import android.support.v7.app.ActionBar;
import android.support.v7.app.AppCompatActivity;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import java.math.BigDecimal;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Transaction;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link AccountEditFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class AccountEditFragment extends Fragment {
    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_ACCOUNT_ID = "ACCOUNT_ID";

    // TODO: Rename and change types of parameters
    private int mAccountId;


    public AccountEditFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param accountId Parameter 1.
     * @return A new instance of fragment AccountEditFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static AccountEditFragment newInstance(int accountId) {
        AccountEditFragment fragment = new AccountEditFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(args);
        return fragment;
    }

    private static final String FIELD_TYPE = "TYPE";
    private static final String FIELD_NAME = "NAME";
    private static final String FIELD_CURRENCY_ID = "CURRENCY_ID";
    private static final String FIELD_INITIAL_BALANCE = "INITIAL_BALANCE";
    private static final String FIELD_CONSIDER = "CONSIDER";
    private static final String FIELD_IS_OPEN = "IS_OPEN";
    private static final String FIELD_DESCRIPTION = "DESCRIPTION";

    private Account mAccount;
    private Currency mCurrency;
    private BigDecimal mInitialBalance = BigDecimal.ZERO;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mAccountId = getArguments().getInt(ARG_ACCOUNT_ID);
        }

        if (getContext() != null) {
            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
            if (mAccountId > 0) {
                mCurrency = db.getCurrencyDao().getForAccount(mAccountId);
                mAccount = db.getAccountDao().get(mAccountId);
            } else {
                mCurrency = db.getCurrencyDao().getMainCurrency();
                mAccount = new Account("", AccountType.Cash, mCurrency);
            }

            if (savedInstanceState != null) {
                if (savedInstanceState.containsKey(FIELD_TYPE)) {
                    mAccount.setType(AccountType.fromInt(savedInstanceState.getInt(FIELD_TYPE)));
                }
                if (savedInstanceState.containsKey(FIELD_NAME)) {
                    mAccount.setName(savedInstanceState.getString(FIELD_NAME));
                }
                if (savedInstanceState.containsKey(FIELD_CURRENCY_ID)) {
                    mCurrency = db.getCurrencyDao().get(savedInstanceState.getInt(FIELD_CURRENCY_ID));
                    mAccount.setCurrencyId(mCurrency.getId());
                }
                if (savedInstanceState.containsKey(FIELD_INITIAL_BALANCE)) {
                    mInitialBalance = (BigDecimal) savedInstanceState.getSerializable(FIELD_INITIAL_BALANCE);
                }
                if (savedInstanceState.containsKey(FIELD_IS_OPEN)) {
                    mAccount.setOpen(savedInstanceState.getBoolean(FIELD_IS_OPEN));
                }
                if (savedInstanceState.containsKey(FIELD_CONSIDER)) {
                    mAccount.setConsiderBalance(savedInstanceState.getBoolean(FIELD_CONSIDER));
                }
                if (savedInstanceState.containsKey(FIELD_DESCRIPTION)) {
                    mAccount.setDescription(savedInstanceState.getString(FIELD_DESCRIPTION));
                }
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(FIELD_TYPE, mAccount.getType().ordinal());
        outState.putString(FIELD_NAME, mAccount.getName());
        outState.putInt(FIELD_CURRENCY_ID, mAccount.getCurrencyId());
        outState.putSerializable(FIELD_INITIAL_BALANCE, mInitialBalance);
        outState.putBoolean(FIELD_IS_OPEN, mAccount.isOpen());
        outState.putBoolean(FIELD_CONSIDER, mAccount.isConsiderBalance());
        outState.putString(FIELD_DESCRIPTION, mAccount.getDescription());
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account_edit, container, false);

        setHasOptionsMenu(true);
        if (getActivity() != null) {
            ActionBar actionbar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionbar != null) {
                actionbar.setDisplayHomeAsUpEnabled(true);
            }
        }

        bindView(view);

        return view;
    }

    private TextInputEditText mNameInputEdit;
    private Button mAmountButton;
    private TextInputEditText mDescriptionEditText;

    private void bindView(View view) {
        Spinner typeSpinner = view.findViewById(R.id.account_edit_type);
        if (mAccountId > 0) {
            typeSpinner.setVisibility(View.GONE);
            view.findViewById(R.id.account_edit_type_title).setVisibility(View.GONE);
        } else if (getContext() != null) {
            ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, new String[] {
                    getString(R.string.account_edit_type_cash),
                    getString(R.string.account_edit_type_bank_account),
                    getString(R.string.account_edit_type_debit_card),
                    getString(R.string.account_edit_type_credit_card),
                    getString(R.string.account_edit_type_credit),
                    getString(R.string.account_edit_type_investments),
                    getString(R.string.account_edit_type_loan),
                    getString(R.string.account_edit_type_other)
            });
            typeSpinner.setAdapter(adapter);
            typeSpinner.setSelection(mAccount.getType() == AccountType.Other ? 7 : mAccount.getType().ordinal());
            typeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> adapterView, View view, int position, long id) {
                    if (position < 7) {
                        mAccount.setType(AccountType.fromInt(position));
                    } else {
                        mAccount.setType(AccountType.Other);
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            });
        }

        mNameInputEdit = view.findViewById(R.id.account_edit_name);
        mNameInputEdit.setText(mAccount.getName());
        mNameInputEdit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                mAccount.setName(mNameInputEdit.getText().toString());
                if (!TextUtils.isEmpty(mAccount.getName())) {
                    ((TextInputLayout)view.findViewById(R.id.account_edit_name_layout)).setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable editable) {

            }
        });

        if (getContext() != null) {
            Spinner currencySpinner = view.findViewById(R.id.account_edit_currency);
            List<Currency> currencies = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getCurrencyDao()
                    .getAll();
            ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1);
            for (int i = 0; i < currencies.size(); ++i) {
                adapter.add(String.format("%s, %s", currencies.get(i).getISOCode(), currencies.get(i).getSuffix()));
            }
            currencySpinner.setAdapter(adapter);
            for (int i = 0; i < currencies.size(); ++i) {
                if (mCurrency.getId() == currencies.get(i).getId()) {
                    currencySpinner.setSelection(i);
                    break;
                }
            }
            currencySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long id) {
                    mCurrency = currencies.get(pos);
                    mAccount.setCurrencyId(mCurrency.getId());
                    updateInitialBalance();
                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            });
        }

        mAmountButton = view.findViewById(R.id.account_edit_initial_balance);
        if (mAccountId > 0) {
            mAmountButton.setVisibility(View.GONE);
            view.findViewById(R.id.account_edit_initial_balance_title).setVisibility(View.GONE);
        } else {
            updateInitialBalance();
            mAmountButton.setOnClickListener(v -> {
                AmountDialogFragment dialog = AmountDialogFragment.newInstance(mInitialBalance, mCurrency, false);
                dialog.setAmountDialogListener(amount -> {
                    mInitialBalance = amount;
                    if (mAccountId == 0) {
                        mAccount.setBalance(mInitialBalance);
                    }
                    updateInitialBalance();
                });
                if (getActivity() != null) {
                    dialog.show(getActivity().getSupportFragmentManager(), "InitialBalanceEditDialog");
                }
            });
        }

        Switch stateSwitch = view.findViewById(R.id.account_edit_status);
        if (mAccountId == 0) {
            view.findViewById(R.id.account_edit_status_title).setVisibility(View.GONE);
            stateSwitch.setVisibility(View.GONE);
            view.findViewById(R.id.account_edit_status_value).setVisibility(View.GONE);
        } else {
            stateSwitch.setChecked(mAccount.isOpen());
            ((TextView) view.findViewById(R.id.account_edit_status_value)).setText(
                    mAccount.isOpen() ?
                            R.string.account_edit_state_open :
                            R.string.account_edit_state_closed
            );
            stateSwitch.setOnCheckedChangeListener((compoundButton, checked) -> {
                ((TextView) view.findViewById(R.id.account_edit_status_value)).setText(
                        checked ?
                                R.string.account_edit_state_open :
                                R.string.account_edit_state_closed
                );
                mAccount.setOpen(checked);
            });
        }

        Switch considerSwitch = view.findViewById(R.id.account_edit_consider);
        considerSwitch.setChecked(mAccount.isConsiderBalance());
        considerSwitch.setOnCheckedChangeListener((compoundButton, checked) -> mAccount.setConsiderBalance(checked));

        mDescriptionEditText = view.findViewById(R.id.account_edit_description);
        mDescriptionEditText.setText(mAccount.getDescription());
        mDescriptionEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
                mAccount.setDescription(mDescriptionEditText.getText().toString());
            }

            @Override
            public void afterTextChanged(Editable editable) {

            }
        });

        view.findViewById(R.id.account_edit_save).setOnClickListener(v -> {
            TextInputLayout til = view.findViewById(R.id.account_edit_name_layout);
            if (mAccount.getName() == null || TextUtils.isEmpty(mAccount.getName())) {
                til.setError(getString(R.string.account_edit_name_empty_error));
                return;
            } else {
                til.setError(null);
            }

            //Saving account
            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
            if (mAccountId > 0) {
                db.getAccountDao().update(mAccount);
            } else {
                int accountId = (int)db.getAccountDao().add(mAccount);
                mAccount.setId(accountId);
                if (mInitialBalance.compareTo(BigDecimal.ZERO) != 0) {
                    Transaction transaction = new Transaction();
                    transaction.setAmount(mInitialBalance);
                    transaction.setAccountId(mAccount.getId());
                    transaction.setConfirmed(true);
                    transaction.setMemo(getString(R.string.account_edit_initial_balance_transaction_memo));
                    db.getTransactionDao().add(transaction);
                }
            }
            if (getActivity() != null) {
                getActivity().onBackPressed();
            }
        });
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

    private void updateInitialBalance() {
        mAmountButton.setText(mCurrency.amountToText(mInitialBalance));
    }

}
