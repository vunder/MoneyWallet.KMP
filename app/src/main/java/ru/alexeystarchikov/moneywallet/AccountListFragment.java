package ru.alexeystarchikov.moneywallet;


import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.support.annotation.NonNull;
import android.support.v4.app.Fragment;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.util.Log;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;

import static android.support.v4.content.ContextCompat.getColor;


/**
 * A simple {@link Fragment} subclass.
 * Use the {@link AccountListFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class AccountListFragment extends Fragment {

    private static final String TAG = AccountListFragment.class.getName();

    private RecyclerView mAccountRecyclerView;
    private AccountListFragment.AccountAdapter mAdapter;
    private Menu mOptionsMenu;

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
//        if (getArguments() != null) {
//            mParam1 = getArguments().getString(ARG_PARAM1);
//            mParam2 = getArguments().getString(ARG_PARAM2);
//        }
    }

    @Override
    public void onResume() {
        super.onResume();

        updateList();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_account_list, container, false);
        mAccountRecyclerView = view.findViewById(R.id.account_recycler_view);
        mAccountRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mAdapter = new AccountAdapter();
        mAccountRecyclerView.setAdapter(mAdapter);

        return view;
    }

    private void updateList() {
        if (getContext() == null)
            return;

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext());
        Boolean showClosedAccounts = preferences.getBoolean("show_closed_accounts", true);
        MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                .getAccountDao()
                .getAll(showClosedAccounts)
                .observe(this, list -> {
                    if (list != null) {
                        //List<String> items = Arrays.asList(preferences.getString("accounts_order", "").split(","));
                        List<String> itemsList = Arrays.asList(preferences.getString("accounts_order", "").split(","));
                        if (itemsList.size() > 0) {
                            Collections.sort(list, (account, t1) -> {
                                String id1 = Integer.toString(account.getId());
                                String id2 = Integer.toString(t1.getId());
                                int i1 = itemsList.indexOf(id1);
                                int i2 = itemsList.indexOf(id2);
                                if (i1 < 0 || i2 < 0)
                                    //Accounts that are not in the list goes to the end of the list
                                    return 1;
                                return i1 - i2;
                            });
                        }
                        mAdapter.setItems(list);
                    }
                });
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        //super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.menu_account_list, menu);

        mOptionsMenu = menu;

        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext());
            Boolean showClosedAccounts = preferences.getBoolean("show_closed_accounts", true);
            menu.findItem(R.id.menu_account_list_show_all).setVisible(!showClosedAccounts);
            menu.findItem(R.id.menu_account_list_show_only_open).setVisible(showClosedAccounts);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.menu_account_list_add:
                Intent accountEditIntent = AccountEditActivity.newIntent(getContext());
                startActivity(accountEditIntent);
                return true;
            case R.id.menu_account_list_show_all:
                mOptionsMenu.findItem(R.id.menu_account_list_show_all).setVisible(false);
                mOptionsMenu.findItem(R.id.menu_account_list_show_only_open).setVisible(true);
                PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext())
                        .edit()
                        .putBoolean("show_closed_accounts", true)
                        .apply();
                updateList();
                return true;
            case R.id.menu_account_list_show_only_open:
                mOptionsMenu.findItem(R.id.menu_account_list_show_all).setVisible(true);
                mOptionsMenu.findItem(R.id.menu_account_list_show_only_open).setVisible(false);
                PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext())
                        .edit()
                        .putBoolean("show_closed_accounts", false)
                        .apply();
                updateList();
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        int position = -1;
        try {
            position = mAdapter.getPosition();
        } catch (Exception e) {
            Log.d(TAG, e.getLocalizedMessage(), e);
            return super.onContextItemSelected(item);
        }
        Account account = mAdapter.mAccounts.get(position);
        switch (item.getItemId()) {
            case R.id.account_item_menu_edit:
                Intent accountEditIntent = AccountEditActivity.newIntent(getContext(), account.getId());
                startActivity(accountEditIntent);
                return true;
            case R.id.account_item_menu_delete:
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.account_delete_title)
                        .setPositiveButton(R.string.account_delete_button_yes, (dialogInterface, what) -> {})
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setCancelable(true)
                        .setMessage(String.format(getString(R.string.account_detele_message), account.getName()))
                        .show();
                MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
                List<Integer> ids = db.getAccountDao().getRelatedAccounts(account.getId());
                db.getAccountDao().remove(account);
                for (int i = 0; i < ids.size(); ++i) {
                    Account otherAccount = db.getAccountDao().get(ids.get(i));
                    otherAccount.setBalance(BigDecimal.valueOf(db.getAccountDao().getBalance(otherAccount.getId())));
                    db.getAccountDao().update(otherAccount);
                }
                getActivity().onBackPressed();
                return true;
        }
        return super.onContextItemSelected(item);
    }

    private class AccountHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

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
            itemView.setOnCreateContextMenuListener(this);
            mImageView = itemView.findViewById(R.id.account_image);
            mNameTextView = itemView.findViewById(R.id.account_name);
            mTypeTextView = itemView.findViewById(R.id.account_type);
            mStatusTextView = itemView.findViewById(R.id.account_closed);
            mBalanceTextView = itemView.findViewById(R.id.account_balance);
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
                        break;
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
                mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountNegativeBalance));
            } else {
                mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountPositiveBalance));
            }
        }

        @Override
        public void onClick(View view) {
            //updating last used account
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext().getApplicationContext());
            preferences.edit().putInt("last_used_account_id", mAccount.getId()).apply();
            //launching account details
            Intent intent = AccountDetailsActivity.newIntent(getContext(), mAccount.getId());
            startActivity(intent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            MenuInflater inflater = getActivity().getMenuInflater();
            inflater.inflate(R.menu.context_menu_account_item, contextMenu);
        }

    }

    private class AccountAdapter extends RecyclerView.Adapter<AccountListFragment.AccountHolder> {

        private List<Account> mAccounts = new ArrayList<>();
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();

        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        public AccountAdapter() {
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
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(position);
                return false;
            });
        }

        @Override
        public AccountListFragment.AccountHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new AccountListFragment.AccountHolder(layoutInflater, parent);
        }

        public void setItems(List<Account> accounts) {
            mAccounts.clear();
            mAccounts.addAll(accounts);
            notifyDataSetChanged();
        }
    }

}
