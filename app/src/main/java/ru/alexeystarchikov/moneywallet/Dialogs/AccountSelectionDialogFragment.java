package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import io.reactivex.Observable;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

import static androidx.core.content.ContextCompat.getColor;
import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class AccountSelectionDialogFragment extends DialogFragment {

    private static final String ARG_ACCOUNT_ID = AccountSelectionDialogFragment.class.getName() + ".ACCOUNT_ID";
    private static final String ARG_EXCLUDE = AccountSelectionDialogFragment.class.getName() + ".EXCLUDE";

    public static Observable<Account> select(FragmentManager fragmentManager, @Nullable Account selected) {
        return select(fragmentManager, selected != null ? selected.getId() : 0, null);
    }

    public static Observable<Account> select(FragmentManager fragmentManager, int selectedId) {
        return select(fragmentManager, selectedId, null);
    }

    public static Observable<Account> select(FragmentManager fragmentManager, List<Integer> exclude) {
        return select(fragmentManager, 0, exclude);
    }

    public static Observable<Account> select(FragmentManager fragmentManager) {
        return select(fragmentManager, 0, null);
    }

    public static Observable<Account> select(FragmentManager fragmentManager, int accountId, List<Integer> exclude) {
        return Observable.create(s -> {
            AccountSelectionDialogFragment fragment = new AccountSelectionDialogFragment();
            Bundle args = new Bundle();
            if (accountId > 0) {
                args.putInt(ARG_ACCOUNT_ID, accountId);
            }
            if (exclude != null && !exclude.isEmpty()) {
                args.putIntegerArrayList(ARG_EXCLUDE, new ArrayList<>(exclude));
            }
            fragment.setArguments(args);
            fragment.show(fragmentManager, "AccountSelectionDialog");
            fragment.setOnAccountSelectionDialogListener(account -> {
                if (account != null) {
                    s.onNext(account);
                }
                s.onComplete();
            });
        });
    }

    private AccountSelectionDialogListener mAccountSelectionDialogListener;
    private RecyclerView mAccountRecyclerView;
    private AccountSelectionDialogFragment.AccountAdapter mAdapter;
    @Inject
    MoneyWalletDatabase mDatabase;

    interface AccountSelectionDialogListener {
        void onAccountSelected(Account account);
    }

    private void setOnAccountSelectionDialogListener(AccountSelectionDialogFragment.AccountSelectionDialogListener listener) {
        mAccountSelectionDialogListener = listener;
    }

    public AccountSelectionDialogFragment() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_account_selection, null, false);
        setupDialog(view);

        return new AlertDialog.Builder(getContext())
                .setCancelable(true)
                .setOnCancelListener(dialogInterface -> setSelectedAccount(null))
                .setView(view)
                .create();
    }

    private Disposable mDisposable;

    private void setupDialog(View dialogView) {
        mAccountRecyclerView = dialogView.findViewById(R.id.recycler_view);
        mAccountRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mAdapter = new AccountSelectionDialogFragment.AccountAdapter();
        mAccountRecyclerView.setAdapter(mAdapter);
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            mDatabase
                    .getAccountDao()
                    .getAll()
                    .observe(this, list -> {
                        if (list != null) {
                            String order_value = preferences.getString(PreferencesHelper.ACCOUNTS_ORDER, "");
                            if (!StringUtils.isEmpty(order_value)) {
                                List<String> itemsList = new ArrayList<>(Arrays.asList(order_value.split(",")));
                                if (!itemsList.isEmpty()) {
                                    int i = 0;
                                    boolean changed = false;
                                    while (i < itemsList.size()) {
                                        Account account = null;
                                        for (int j = 0; j < list.size(); ++j) {
                                            if (!StringUtils.textChanged(Integer.toString(list.get(j).getId()), itemsList.get(i))) {
                                                account = list.get(j);
                                                break;
                                            }
                                        }
                                        if (account != null) {
                                            list.remove(account);
                                            list.add(i, account);
                                            ++i;
                                        } else {
                                            itemsList.remove(i);
                                            changed = true;
                                        }
                                    }
                                    if (changed) {
                                        preferences.edit().putString(PreferencesHelper.ACCOUNTS_ORDER, TextUtils.join(",", itemsList)).apply();
                                    }
                                }
                            }
                            boolean showClosedAccounts = preferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true);
                            if (!showClosedAccounts) {
                                int i = 0;
                                while (i < list.size()) {
                                    if (!list.get(i).isOpen()) {
                                        list.remove(i);
                                    } else {
                                        ++i;
                                    }
                                }
                            }
                            if (getArguments() != null && getArguments().containsKey(ARG_EXCLUDE)) {
                                List<Account> newList = new ArrayList<>();
                                List<Integer> exclude = getArguments().getIntegerArrayList(ARG_EXCLUDE);
                                if (exclude != null) {
                                    for (Account account : list) {
                                        if (!exclude.contains(account.getId())) {
                                            newList.add(account);
                                        }
                                    }
                                    list = newList;
                                }
                            }
                        }
                        mAdapter.setItems(list);
                        if (getArguments() != null && getArguments().containsKey(ARG_ACCOUNT_ID) && list != null) {
                            int id = getArguments().getInt(ARG_ACCOUNT_ID);
                            for (int i = 0; i < list.size(); ++i) {
                                if (list.get(i).getId() == id) {
                                    mAccountRecyclerView.scrollToPosition(i);
                                    break;
                                }
                            }
                        }
                    });
            SearchView searchView = dialogView.findViewById(R.id.search_view);
            mDisposable = RxSearchView.queryTextChangeEvents(searchView)
                    .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                    .distinctUntilChanged()
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(this::queryAccounts);
        }
    }

    private void queryAccounts(String searchText) {
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            mDatabase
                    .getAccountDao()
                    .getAll(searchText)
                    .observe(this, list -> {
                        String value = preferences.getString(PreferencesHelper.ACCOUNTS_ORDER, "");
                        if (value == null) {
                            value = "";
                        }
                        List<String> itemsList = new ArrayList<>(Arrays.asList(value.split(",")));
                        if (!itemsList.isEmpty()) {
                            int i = 0;
                            boolean changed = false;
                            while (i < itemsList.size()) {
                                Account account = null;
                                for (int j = 0; j < list.size(); ++j) {
                                    if (!StringUtils.textChanged(Integer.toString(list.get(j).getId()), itemsList.get(i))) {
                                        account = list.get(j);
                                        break;
                                    }
                                }
                                if (account != null) {
                                    list.remove(account);
                                    list.add(i, account);
                                    ++i;
                                } else {
                                    itemsList.remove(i);
                                    changed = true;
                                }
                            }
                            if (changed) {
                                preferences.edit().putString(PreferencesHelper.ACCOUNTS_ORDER, TextUtils.join(",", itemsList)).apply();
                            }
                        }
                        if (getArguments() != null && getArguments().containsKey(ARG_EXCLUDE)) {
                            List<Account> newList = new ArrayList<>();
                            List<Integer> exclude = getArguments().getIntegerArrayList(ARG_EXCLUDE);
                            if (exclude != null) {
                                for (Account account : list) {
                                    if (!exclude.contains(account.getId())) {
                                        newList.add(account);
                                    }
                                }
                                list = newList;
                            }
                        }
                        mAdapter.setItems(list);
                    });
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    private void setSelectedAccount(Account account) {
        if (mAccountSelectionDialogListener != null) {
            mAccountSelectionDialogListener.onAccountSelected(account);
            dismiss();
        }
    }

    private class AccountHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

        //private ImageView mImageView;
        private TextView mNameTextView;
        private TextView mBalanceTextView;
        private Account mAccount;

        AccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_simple_account, parent, false));

            itemView.setOnClickListener(this);
            //mImageView = itemView.findViewById(R.id.account_image);
            mNameTextView = itemView.findViewById(R.id.account_simple_name);
            mBalanceTextView = itemView.findViewById(R.id.account_simple_balance);
        }

        public void bind(Account account, Currency currency) {
            mAccount = account;
            //            if (mAccount.hasImage()) {
//                Bitmap bmp = BitmapFactory.decodeByteArray(mAccount.getImage(), 0,
//                        mAccount.getImage().length);
//                mImageView.setImageBitmap(bmp);
//            } else {
//                switch (mAccount.getType()) {
//                    case BankAccount:
//                        mImageView.setImageResource(R.drawable.account_type_bankaccount);
//                        break;
//                    case Cash:
//                        mImageView.setImageResource(R.drawable.account_type_cash);
//                        break;
//                    case Credit:
//                        mImageView.setImageResource(R.drawable.account_type_bankloan);
//                        break;
//                    case CreditCard:
//                        mImageView.setImageResource(R.drawable.account_type_card);
//                        break;
//                    case DebitCard:
//                        mImageView.setImageResource(R.drawable.account_type_card);
//                        break;
//                    case Investments:
//                        mImageView.setImageResource(R.drawable.account_type_investments);
//                        break;
//                    case Loan:
//                        mImageView.setImageResource(R.drawable.account_type_loan);
//                        break;
//                    case Other:
//                        mImageView.setImageResource(R.drawable.account_type_other);
//                    default:
//                        mImageView.setImageResource(android.R.color.transparent);
//                        break;
//                }
//            }
            if (getContext() != null) {
                mNameTextView.setText(mAccount.getName());
                if (mAccount.getBalance() == null) {
                    mAccount.setBalance(BigDecimal.valueOf(
                            mDatabase
                                    .getAccountDao()
                                    .getBalance(mAccount.getId())
                    ));
                }
                mBalanceTextView.setText(currency.amountToText(mAccount.getBalance()));
                if (mAccount.getBalance().compareTo(BigDecimal.ZERO) < 0) {
                    mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountNegativeBalance));
                } else {
                    mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountPositiveBalance));
                }
            }
        }

        @Override
        public void onClick(View view) {
            setSelectedAccount(mAccount);
        }

    }

    private class AccountAdapter extends RecyclerView.Adapter<AccountSelectionDialogFragment.AccountHolder> {

        private List<Account> mAccounts = new ArrayList<>();
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();

        AccountAdapter() {
        }

        @Override
        public int getItemCount() {
            return mAccounts.size();
        }

        @Override
        public void onBindViewHolder(@NonNull AccountSelectionDialogFragment.AccountHolder holder, int position) {
            Account account = mAccounts.get(position);
            Currency currency = mCurrencies.get(account.getCurrencyId());
            if (currency == null) {
                currency = mDatabase
                        .getCurrencyDao()
                        .get(account.getCurrencyId());
                mCurrencies.put(account.getCurrencyId(), currency);
            }
            holder.bind(account, currency);
        }

        @NonNull
        @Override
        public AccountSelectionDialogFragment.AccountHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new AccountSelectionDialogFragment.AccountHolder(layoutInflater, parent);
        }

        void setItems(List<Account> accounts) {
            mAccounts.clear();
            mAccounts.addAll(accounts);
            notifyDataSetChanged();
        }
    }

}
