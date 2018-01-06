package ru.alexeystarchikov.moneywallet;


import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.v4.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Currency;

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
                mAccount.setType(AccountType.fromValue(savedInstanceState.getInt(FIELD_TYPE)));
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
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account_edit, container, false);

        bindView(view);

        return view;
    }

    private void bindView(View view) {

    }

}
