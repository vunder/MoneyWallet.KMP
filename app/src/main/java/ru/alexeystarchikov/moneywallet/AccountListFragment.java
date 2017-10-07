package ru.alexeystarchikov.moneywallet;


import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.support.v4.content.ContextCompat;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;


/**
 * A simple {@link Fragment} subclass.
 * Use the {@link AccountListFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class AccountListFragment extends Fragment {

    private RecyclerView mAccountRecyclerView;
    private AccountListFragment.AccountAdapter mAdapter;

    public AccountListFragment() {
        // Required empty public constructor
    }

    public static AccountListFragment newInstance() {
        AccountListFragment fragment = new AccountListFragment();
        Bundle args = new Bundle();
//        args.putString(ARG_PARAM1, param1);
//        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
//            mParam1 = getArguments().getString(ARG_PARAM1);
//            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_account_list, container, false);
        mAccountRecyclerView = view.findViewById(R.id.account_recycler_view);
        mAccountRecyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));

        updateUI();

        return view;
    }

    private void updateUI() {
        List<Account> accounts = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getAccountDao()
                .getAll();
        mAdapter = new AccountListFragment.AccountAdapter(accounts);
        mAccountRecyclerView.setAdapter(mAdapter);
    }

    private class AccountHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        private ImageView mImageView;
        private TextView mNameTextView;
        private TextView mTypeTextView;
        private TextView mStatusTextView;
        private TextView mBalanceTextView;
        private Account mAccount;
        private Currency mCurrency;

        public AccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_account, parent, false));

            itemView.setOnClickListener(this);
            mImageView = (ImageView) itemView.findViewById(R.id.account_image);
            mNameTextView = (TextView)itemView.findViewById(R.id.account_name);
            mTypeTextView = (TextView)itemView.findViewById(R.id.account_type);
            mStatusTextView = (TextView)itemView.findViewById(R.id.account_closed);
            mBalanceTextView = (TextView)itemView.findViewById(R.id.account_balance);
        }

        public void bind(Account account, Currency currency) {
            mAccount = account;
            mCurrency = currency;
            if (mAccount.hasImage()) {
                Bitmap bmp = BitmapFactory.decodeByteArray(mAccount.getImage(), 0,
                        mAccount.getImage().length);
                mImageView.setImageBitmap(bmp);
            } else {
                switch (mAccount.getType()) {
                    case BankAccount:
                        mImageView.setImageResource(R.mipmap.account_type_bankaccount);
                        break;
                    case Cash:
                        mImageView.setImageResource(R.mipmap.account_type_cash);
                        break;
                    case Credit:
                        mImageView.setImageResource(R.mipmap.account_type_bankload);
                        break;
                    case CreditCard:
                        mImageView.setImageResource(R.mipmap.account_type_creditcard);
                        break;
                    case DebitCard:
                        mImageView.setImageResource(R.mipmap.account_type_debitcard);
                        break;
                    case Investments:
                        mImageView.setImageResource(R.mipmap.account_type_investments);
                        break;
                    case Loan:
                        mImageView.setImageResource(R.mipmap.account_type_loan);
                        break;
                    case Other:
                        mImageView.setImageResource(R.mipmap.account_type_other);
                    default:
                        mImageView.setImageResource(android.R.color.transparent);
                        break;
                }
            }
            mStatusTextView.setVisibility(mAccount.isOpen() ? View.GONE : View.VISIBLE);
            mNameTextView.setText(mAccount.getName());
            if (mAccount.getBalance() == null) {
                mAccount.setBalance(BigDecimal.valueOf(
                        MoneyWalletDatabase
                                .getInstance(getContext().getApplicationContext())
                                .getAccountDao()
                                .getBalance(mAccount.getId())
                ));
            }
            switch (mAccount.getType()) {
                case BankAccount:
                    mTypeTextView.setText(R.string.account_type_bankaccount);
                    break;
                case Cash:
                    mTypeTextView.setText(R.string.account_type_cash);
                    break;
                case Credit:
                    mTypeTextView.setText(R.string.account_type_credit);
                    break;
                case CreditCard:
                    mTypeTextView.setText(R.string.account_type_creditcard);
                    break;
                case DebitCard:
                    mTypeTextView.setText(R.string.account_type_debitcard);
                    break;
                case Investments:
                    mTypeTextView.setText(R.string.account_type_investments);
                    break;
                case Loan:
                    mTypeTextView.setText(R.string.account_type_loan);
                    break;
                case Other:
                    mTypeTextView.setText(R.string.account_type_other);
            }
            mBalanceTextView.setText(mCurrency.amountToText(mAccount.getBalance()));
            if (mAccount.getBalance().compareTo(BigDecimal.ZERO) < 0) {
                mBalanceTextView.setTextColor(ContextCompat.getColor(getContext(), R.color.accountNegativeBalance));
            } else {
                mBalanceTextView.setTextColor(ContextCompat.getColor(getContext(), android.R.color.tab_indicator_text));
            }
        }

        @Override
        public void onClick(View view) {
            Intent intent = AccountDetailsActivity.newIntent(getActivity(), mAccount.getId());
            startActivity(intent);
        }
    }

    private class AccountAdapter extends RecyclerView.Adapter<AccountListFragment.AccountHolder> {

        private List<Account> mAccounts;
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();

        public AccountAdapter(List<Account> accounts) {
            mAccounts = accounts;
        }

        @Override
        public int getItemCount() {
            return mAccounts.size();
        }

        @Override
        public void onBindViewHolder(AccountListFragment.AccountHolder holder, int position) {
            Account account = mAccounts.get(position);
            Currency currency = mCurrencies.get(account.getCurrencyId());
            if (currency == null) {
                currency = MoneyWalletDatabase
                        .getInstance(getContext().getApplicationContext())
                        .getCurrencyDao()
                        .get(account.getCurrencyId());
                mCurrencies.put(account.getCurrencyId(), currency);
            }
            holder.bind(account, currency);
        }

        @Override
        public AccountListFragment.AccountHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getActivity());
            return new AccountListFragment.AccountHolder(layoutInflater, parent);
        }
    }

}
