package ru.alexeystarchikov.moneywallet;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.AccountSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountGroupEditViewModel;

import static androidx.core.content.ContextCompat.getColor;
import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class AccountGroupEditFragment extends Fragment implements OnBackPressed {

    private static final String ARG_ACCOUNT_GROUP_ID = "ARG_ACCOUNT_GROUP_ID";

    public static AccountGroupEditFragment newInstance(int accountGroupId) {
        AccountGroupEditFragment fragment = new AccountGroupEditFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_ACCOUNT_GROUP_ID, accountGroupId);
        fragment.setArguments(args);
        return fragment;
    }

    private int mGroupId;
    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private AccountGroupEditViewModel mViewModel;
    private Unbinder mUnbinder;
    private CompositeDisposable mDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mGroupId = getArguments().getInt(ARG_ACCOUNT_GROUP_ID, 0);
        }

        Activity activity = getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
            activity.setTitle(mGroupId > 0 ? R.string.account_group_edit_title : R.string.account_group_create_title);
        }

        mViewModel = ViewModelProviders.of(this, mViewModelFactory).get(AccountGroupEditViewModel.class);
        mViewModel.setGroupId(mGroupId);
    }

    @BindView(R.id.account_group_accounts)
    RecyclerView mRecyclerView;
    private AccountAdapter mAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_account_group_edit, container, false);

        mUnbinder = ButterKnife.bind(this, view);

        bindView();

        setHasOptionsMenu(true);
        if (getActivity() != null) {
            ActionBar actionbar = ((AppCompatActivity) getActivity()).getSupportActionBar();
            if (actionbar != null) {
                actionbar.setDisplayHomeAsUpEnabled(true);
            }
        }

        return view;
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.account_group_edit_delete) {
            int position;
            try {
                position = mAdapter.getPosition();
            } catch (Exception e) {
                return super.onContextItemSelected(item);
            }
            Account account = mAdapter.mAccounts.get(position);
            mViewModel.deleteAccount(account);
            return true;
        }
        return super.onContextItemSelected(item);
    }

    @Override
    public void onDestroyView() {
        mDisposable.dispose();
        mUnbinder.unbind();

        super.onDestroyView();
    }

    @Override
    public boolean onBackPressed() {
        if (mViewModel.hadChanged() && getActivity() != null) {
            new AlertDialog.Builder(getActivity())
                    .setTitle(R.string.account_group_edit_has_changed)
                    .setMessage(R.string.account_group_edit_cancel_changes)
                    .setPositiveButton(R.string.account_group_edit_confirm_cancel,
                            (dialogInterface, what) -> {
                                mViewModel.discartChanges();
                                getActivity().onBackPressed();
                            })
                    .setNegativeButton(R.string.dialog_no, null)
                    .show();
            return false;
        }
        return true;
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

    @BindView(R.id.account_group_name)
    TextInputEditText mGroupName;

    @OnClick(R.id.account_group_add_account)
    void addAccount() {
        List<Integer> ids = new ArrayList<>();
        List<Account> accounts = mViewModel.accounts().getValue();
        if (accounts != null) {
            for (Account account : accounts) {
                ids.add(account.getId());
            }
        }
        mDisposable.add(
                AccountSelectionDialogFragment.select(getFragmentManager(), ids)
                        .subscribe(account -> mViewModel.addAccount(account))
        );
    }

    @OnClick(R.id.account_group_save)
    void save_group() {
        if (StringUtils.isEmpty(mViewModel.name().getValue())) {
            mGroupName.setError(getString(R.string.account_group_edit_name_empty_error));
            return;
        } else {
            mGroupName.setError(null);
        }

        mViewModel.save();

        if (getActivity() != null) {
            getActivity().onBackPressed();
        }
    }

    private void bindView() {
        mDisposable.add(
                RxTextView.textChanges(mGroupName)
                        .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                        .distinctUntilChanged()
                        .subscribe(text -> mViewModel.raiseName(text))
        );

        mAdapter = new AccountAdapter();
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mRecyclerView.setAdapter(mAdapter);
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mViewModel.name().observe(getViewLifecycleOwner(), text -> {
            String name = mGroupName.getText() != null
                    ? mGroupName.getText().toString()
                    : "";
            if (StringUtils.textChanged(text, name)) {
                mGroupName.setText(text);
            }
        });
        mViewModel.accounts().observe(getViewLifecycleOwner(), list -> mAdapter.setItems(list));
    }

    private class AccountHolder extends RecyclerView.ViewHolder
            implements View.OnCreateContextMenuListener {

        private ImageView mImageView;
        private TextView mNameTextView;
        private TextView mTypeTextView;
        private TextView mStatusTextView;
        TextView mBalanceTextView;

        AccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_account, parent, false));

            itemView.setOnCreateContextMenuListener(this);
            mImageView = itemView.findViewById(R.id.account_image);
            mNameTextView = itemView.findViewById(R.id.account_name);
            mTypeTextView = itemView.findViewById(R.id.account_type);
            mStatusTextView = itemView.findViewById(R.id.account_closed);
            mBalanceTextView = itemView.findViewById(R.id.account_balance);
        }

        public void bind(Account account, Currency currency) {
            if (account.hasImage() && account.getImage() != null) {
                Bitmap bmp = BitmapFactory.decodeByteArray(account.getImage(), 0,
                        account.getImage().length);
                mImageView.setImageBitmap(bmp);
            } else {
                switch (account.getType()) {
                    case BankAccount:
                        mImageView.setImageResource(R.drawable.account_type_bankaccount);
                        break;
                    case Cash:
                        mImageView.setImageResource(R.drawable.account_type_cash);
                        break;
                    case Credit:
                        mImageView.setImageResource(R.drawable.account_type_bankload);
                        break;
                    case CreditCard:
                        mImageView.setImageResource(R.drawable.account_type_creditcard);
                        break;
                    case DebitCard:
                        mImageView.setImageResource(R.drawable.account_type_debitcard);
                        break;
                    case Investments:
                        mImageView.setImageResource(R.drawable.account_type_investments);
                        break;
                    case Loan:
                        mImageView.setImageResource(R.drawable.account_type_loan);
                        break;
                    case Other:
                        mImageView.setImageResource(R.drawable.account_type_other);
                        break;
                    default:
                        mImageView.setImageResource(android.R.color.transparent);
                        break;
                }
            }
            mStatusTextView.setVisibility(account.isOpen() ? View.GONE : View.VISIBLE);
            mNameTextView.setText(account.getName());
            if (account.getBalance() == null) {
                account.setBalance(BigDecimal.valueOf(
                        mDatabase.getAccountDao().getBalance(account.getId())
                ));
            }
            switch (account.getType()) {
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
            mBalanceTextView.setText(currency.amountToText(account.getBalance()));
            if (getContext() != null) {
                if (account.getBalance().compareTo(BigDecimal.ZERO) < 0) {
                    mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountNegativeBalance));
                } else {
                    mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountPositiveBalance));
                }
            }
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_group_edit_account_item, contextMenu);
            }
        }

    }

    private class LoanAccountHolder extends AccountHolder {

        private TextView mBalanceCaption;

        LoanAccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater, parent);

            mBalanceCaption = itemView.findViewById(R.id.account_balance_caption);
        }

        @Override
        public void bind(Account account, Currency currency) {
            super.bind(account, currency);

            mBalanceTextView.setText(currency.amountToText(account.getBalance().abs()));
            mBalanceTextView.setVisibility(View.VISIBLE);
            if (account.getBalance().compareTo(BigDecimal.ZERO) > 0) {
                mBalanceCaption.setText(R.string.account_loan_owes_you);
            } else if (account.getBalance().compareTo(BigDecimal.ZERO) < 0) {
                mBalanceCaption.setText(R.string.account_loan_you_owe);
            } else {
                mBalanceCaption.setText(R.string.dialog_ok);
                mBalanceTextView.setVisibility(View.GONE);
            }
        }
    }

    private class AccountAdapter extends RecyclerView.Adapter<AccountHolder> {

        private List<Account> mAccounts = new ArrayList<>();
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();

        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        AccountAdapter() {
        }

        @Override
        public int getItemCount() {
            return mAccounts.size();
        }

        @SuppressLint("ClickableViewAccessibility")
        @Override
        public void onBindViewHolder(@NonNull AccountHolder holder, int position) {
            Account account = mAccounts.get(position);
            Currency currency = mCurrencies.get(account.getCurrencyId());
            if (currency == null) {
                currency = mDatabase.getCurrencyDao().get(account.getCurrencyId());
                if (currency == null) {
                    currency = mDatabase.getCurrencyDao().getMainCurrency();
                }
                mCurrencies.put(account.getCurrencyId(), currency);
            }
            holder.bind(account, currency);
        }

        @NonNull
        @Override
        public AccountHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            AccountHolder viewHolder;
            if (AccountType.fromInt(viewType) == AccountType.Loan) {
                viewHolder = new LoanAccountHolder(layoutInflater, parent);
            } else {
                viewHolder = new AccountHolder(layoutInflater, parent);
            }
            viewHolder.itemView.setOnLongClickListener(v -> {
                setPosition(viewHolder.getAdapterPosition());
                return false;
            });
            return viewHolder;
        }

        @Override
        public int getItemViewType(int position) {
            return mAccounts.get(position).getType().getInt();
        }

        void setItems(List<Account> accounts) {
            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(accounts, mAccounts));
            diffResult.dispatchUpdatesTo(this);
            mAccounts = accounts;

//            mAccounts.clear();
//            mAccounts.addAll(accounts);
//            notifyDataSetChanged();
        }

        private class MyDiffCallback extends DiffUtil.Callback {

            List<Account> oldAccounts;
            List<Account> newAccounts;

            MyDiffCallback(List<Account> newItems, List<Account> oldItems) {
                this.newAccounts = newItems;
                this.oldAccounts = oldItems;
            }

            @Override
            public int getOldListSize() {
                return oldAccounts != null ? oldAccounts.size() : 0;
            }

            @Override
            public int getNewListSize() {
                return newAccounts != null ? newAccounts.size() : 0;
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return oldAccounts.get(oldItemPosition).getId() == newAccounts.get(newItemPosition).getId();
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return oldAccounts.get(oldItemPosition).equals(newAccounts.get(newItemPosition));
            }

            @Nullable
            @Override
            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
                //you can return particular field for changed item.
                return super.getChangePayload(oldItemPosition, newItemPosition);
            }

        }

    }
}
