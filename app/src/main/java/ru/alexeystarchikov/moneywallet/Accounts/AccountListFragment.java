package ru.alexeystarchikov.moneywallet.Accounts;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.Animatable2;
import android.graphics.drawable.AnimatedVectorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.brandongogetap.stickyheaders.StickyLayoutManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.leinardi.android.speeddial.SpeedDialView;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;
import java.util.StringTokenizer;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.vectordrawable.graphics.drawable.Animatable2Compat;
import androidx.vectordrawable.graphics.drawable.AnimatedVectorDrawableCompat;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.OnBackPressed;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.TransactionActivity;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.ScannerHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

import static androidx.core.content.ContextCompat.getColor;

public class AccountListFragment extends Fragment implements OnBackPressed {

    private static final String TAG = AccountListFragment.class.getName();

    public static AccountListFragment newInstance() {
        AccountListFragment fragment = new AccountListFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    private RecyclerView mRecyclerView;
    private AccountAdapter mAdapter;
    private AccountsGroupsAdapter mGroupsAdapter;
    private Menu mOptionsMenu;
    @Inject
    MoneyWalletDatabase mDatabase;
    private boolean mViewGroups = false;

    public AccountListFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Activity activity = getActivity();
        if (activity != null) {
            ((App) activity.getApplication()).getAppComponent().inject(this);
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(activity);
            mViewGroups = preferences.getBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, false);
        }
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

        mRecyclerView = view.findViewById(R.id.account_recycler_view);
        mAdapter = new AccountAdapter();
        AccountTouchHelper helper = new AccountTouchHelper(mAdapter);
        ItemTouchHelper touchHelper = new ItemTouchHelper(helper);
        mAdapter.setTouchHelper(touchHelper);
        touchHelper.attachToRecyclerView(mRecyclerView);

        boolean preserveDecimals = false;
        if (getContext() != null) {
            preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
        }
        mGroupsAdapter = new AccountsGroupsAdapter(mDatabase, null, preserveDecimals);

        if (mViewGroups) {
            StickyLayoutManager layoutManager = new StickyLayoutManager(getContext(), () -> mGroupsAdapter.getAdapterData());
            layoutManager.elevateHeaders(true);
            mRecyclerView.setLayoutManager(layoutManager);
            mRecyclerView.setAdapter(mGroupsAdapter);
        } else {
            mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            mRecyclerView.setAdapter(mAdapter);
        }

        SpeedDialView speedDialView = view.findViewById(R.id.button_add);
        speedDialView.inflate(R.menu.menu_accounts_add_action);
        speedDialView.setOnActionSelectedListener(actionItem -> {
            if (!mDatabase.getAccountDao().hasItems() && (actionItem.getId() != R.id.add_account) && (actionItem.getId() != R.id.add_account_group)) {
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.transaction_create_title)
                        .setMessage(R.string.transaction_cannot_create_without_accounts)
                        .setPositiveButton(R.string.dialog_ok, null)
                        .show();
                return false;
            }

            switch (actionItem.getId()) {
                case R.id.add_account:
                    Intent accountEditIntent = AccountEditActivity.newIntent(getContext());
                    startActivity(accountEditIntent);
                    break;
                case R.id.add_account_group:
                    Intent accountGroupEditIntent = AccountGroupEditActivity.newIntent(getContext());
                    startActivity(accountGroupEditIntent);
                    break;
                case R.id.add_transaction:
                    Intent transactionIntent = TransactionActivity.newIntent(getContext());
                    startActivity(transactionIntent);
                    break;
                case R.id.add_scheduled_transaction:
                    Intent scheduledTransactionIntent = TransactionActivity.newScheduledIntent(getContext(), 0);
                    startActivity(scheduledTransactionIntent);
                    break;
                case R.id.scan_qrcode:
                    ScannerHelper.startScanActivity(this);
                    break;
            }
            return false;
        });

        return view;
    }

    private void updateList() {
        if (getContext() == null)
            return;

        mDatabase.getAccountDao().getGroups().removeObservers(this);
        mDatabase.getAccountDao().getGroups().observe(this, list -> {
            boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
            mGroupsAdapter.setItems(list, preserveDecimals);
        });

        mDatabase.getAccountDao().getAll().removeObservers(this);
        mDatabase.getAccountDao().getAll().observe(this, list -> {
            if (list != null) {
                PreferencesHelper.reorderAccountList(list, getContext());
                mAdapter.setItems(list);
            }
        });
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        //super.onCreateOptionsMenu(menu, inflater);
        inflater.inflate(R.menu.menu_account_list, menu);

        mOptionsMenu = menu;

        if (getActivity() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getActivity());
            boolean showClosedAccounts = preferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true);
            menu.findItem(R.id.menu_account_list_show_all).setVisible(!showClosedAccounts);
            menu.findItem(R.id.menu_account_list_show_only_open).setVisible(showClosedAccounts);
            if (mViewGroups) {
                switchOptionsToGroups();
            } else {
                switchOptionsToAccounts();
            }
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (getContext() == null)
            return super.onOptionsItemSelected(item);

        switch (item.getItemId()) {
            case R.id.menu_account_list_add:
                if (mOptionsMenu.findItem(R.id.menu_account_view_mode).getTitle().toString().equals(getString(R.string.account_group_view_groups))) {
                    Intent accountEditIntent = AccountEditActivity.newIntent(getContext());
                    startActivity(accountEditIntent);
                } else {
                    Intent accountGroupEditIntent = AccountGroupEditActivity.newIntent(getContext());
                    startActivity(accountGroupEditIntent);
                }
                return true;
            case R.id.menu_account_view_mode:
                Drawable icon = item.getIcon();
                if (icon instanceof AnimatedVectorDrawableCompat) {
                    AnimatedVectorDrawableCompat compatIcon = (AnimatedVectorDrawableCompat) icon;
                    compatIcon.clearAnimationCallbacks();
                    compatIcon.start();
                    if (item.getTitle().toString().equals(getString(R.string.account_group_view_groups))) {
                        //Switched to groups view
                        compatIcon.registerAnimationCallback(new Animatable2Compat.AnimationCallback() {
                            @Override
                            public void onAnimationEnd(Drawable drawable) {
                                switchToGroups();
                            }
                        });
                    } else {
                        //Switched to accounts view
                        compatIcon.registerAnimationCallback(new Animatable2Compat.AnimationCallback() {
                            @Override
                            public void onAnimationEnd(Drawable drawable) {
                                switchToAccounts();
                            }
                        });
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    AnimatedVectorDrawable drawableIcon = (AnimatedVectorDrawable) icon;
                    drawableIcon.start();
                    if (item.getTitle().toString().equals(getString(R.string.account_group_view_groups))) {
                        //Switched to groups view
                        drawableIcon.registerAnimationCallback(new Animatable2.AnimationCallback() {
                            @Override
                            public void onAnimationEnd(Drawable drawable) {
                                switchToGroups();
                            }
                        });
                    } else {
                        //Switched to accounts view
                        drawableIcon.registerAnimationCallback(new Animatable2.AnimationCallback() {
                            @Override
                            public void onAnimationEnd(Drawable drawable) {
                                switchToAccounts();
                            }
                        });
                    }
                } else {
                    if (item.getTitle().toString().equals(getString(R.string.account_group_view_groups))) {
                        //Switched to groups view
                        switchToGroups();
                    } else {
                        //Switched to accounts view
                        switchToAccounts();
                    }
                }
                return true;
            case R.id.menu_account_list_show_all:
                mOptionsMenu.findItem(R.id.menu_account_list_show_all).setVisible(false);
                mOptionsMenu.findItem(R.id.menu_account_list_show_only_open).setVisible(true);
                PreferenceManager.getDefaultSharedPreferences(getContext())
                        .edit()
                        .putBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)
                        .apply();
                updateList();
                return true;
            case R.id.menu_account_list_show_only_open:
                mOptionsMenu.findItem(R.id.menu_account_list_show_all).setVisible(true);
                mOptionsMenu.findItem(R.id.menu_account_list_show_only_open).setVisible(false);
                PreferenceManager.getDefaultSharedPreferences(getContext())
                        .edit()
                        .putBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, false)
                        .apply();
                updateList();
                return true;
            case R.id.menu_account_list_reorder:
                View view = getView();
                if (view != null) {
                    mAdapter.setReorderMode(true);
                    item.setEnabled(false);
                    view.findViewById(R.id.button_add).setVisibility(View.GONE);
                    FloatingActionButton button = view.findViewById(R.id.account_list_reorder_apply);
                    ((View) button).setVisibility(View.VISIBLE);
                    button.setOnClickListener(v -> reorderAccount(true));
                    mOptionsMenu.findItem(R.id.menu_account_view_mode).setEnabled(false);
                }
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void switchToGroups() {
        mViewGroups = true;
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            preferences.edit().putBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, mViewGroups).apply();
        }
        //Changing layout and adapter
        StickyLayoutManager layoutManager = new StickyLayoutManager(getContext(), () -> mGroupsAdapter.getAdapterData());
        layoutManager.elevateHeaders(true);
        mRecyclerView.setLayoutManager(layoutManager);
        mRecyclerView.setAdapter(mGroupsAdapter);
        //Options
        switchOptionsToGroups();
    }

    private void switchOptionsToGroups() {
        mOptionsMenu.findItem(R.id.menu_account_list_add).setTitle(R.string.account_group_create_title);
        mOptionsMenu.findItem(R.id.menu_account_list_reorder).setEnabled(false);
        mOptionsMenu.findItem(R.id.menu_account_list_show_only_open).setEnabled(false);
        MenuItem item = mOptionsMenu.findItem(R.id.menu_account_view_mode);
        item.setIcon(R.drawable.ic_anim_list_folder);
        item.setTitle(R.string.account_group_view_accounts);
    }

    private void switchToAccounts() {
        mViewGroups = false;
        if (getContext() != null) {
            SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
            preferences.edit().putBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, mViewGroups).apply();
        }
        //Changing layout and adapter
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mRecyclerView.setAdapter(mAdapter);
        //Options
        switchOptionsToAccounts();
    }

    private void switchOptionsToAccounts() {
        mOptionsMenu.findItem(R.id.menu_account_list_add).setTitle(R.string.account_edit_create_account);
        mOptionsMenu.findItem(R.id.menu_account_list_reorder).setEnabled(true);
        mOptionsMenu.findItem(R.id.menu_account_list_show_only_open).setEnabled(true);
        MenuItem item = mOptionsMenu.findItem(R.id.menu_account_view_mode);
        item.setIcon(R.drawable.ic_anim_folder_list);
        item.setTitle(R.string.account_group_view_groups);
    }

    private void reorderAccount(boolean apply) {
        mOptionsMenu.findItem(R.id.menu_account_view_mode).setEnabled(true);
        if (getView() != null) {
            MenuItem item = mOptionsMenu.findItem(R.id.menu_account_list_reorder);
            FloatingActionButton button = getView().findViewById(R.id.account_list_reorder_apply);

            if (apply) {
                String[] ids = new String[mAdapter.mAccounts.size()];
                for (int i = 0; i < mAdapter.mAccounts.size(); ++i) {
                    ids[i] = String.format(Locale.getDefault(), "%d", mAdapter.mAccounts.get(i).getId());
                }
                if (getContext() != null) {
                    SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                    preferences.edit().putString(PreferencesHelper.ACCOUNTS_ORDER, TextUtils.join(",", ids)).apply();
                }
            }

            mAdapter.setReorderMode(false);
            item.setEnabled(true);
            button.setOnClickListener(null);
            ((View) button).setVisibility(View.GONE);
            getView().findViewById(R.id.button_add).setVisibility(View.VISIBLE);
        }
        updateList();
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        int position;
        Account account;
        try {
            if (mViewGroups) {
                position = mGroupsAdapter.getPosition();
                if (position < 0 || position >= mAdapter.getItemCount())
                    return super.onContextItemSelected(item);
                account = mGroupsAdapter.getAccount(position);
            } else {
                position = mAdapter.getPosition();
                if (position < 0 || position >= mAdapter.getItemCount())
                    return super.onContextItemSelected(item);
                account = mAdapter.mAccounts.get(position);
            }
        } catch (Exception e) {
            Log.d(TAG, e.getLocalizedMessage(), e);
            return super.onContextItemSelected(item);
        }

        switch (item.getItemId()) {
            case R.id.account_item_menu_edit:
                Intent accountEditIntent = AccountEditActivity.newIntent(getContext(), account.getId());
                startActivity(accountEditIntent);
                return true;
            case R.id.account_item_menu_delete:
                new AlertDialog.Builder(getContext())
                        .setTitle(R.string.account_delete_title)
                        .setPositiveButton(R.string.account_delete_button_yes, (dialogInterface, what) -> {
                            List<Integer> ids = mDatabase.getAccountDao().getRelatedAccounts(account.getId());
                            mDatabase.getAccountDao().remove(account);
                            for (int i = 0; i < ids.size(); ++i) {
                                Account otherAccount = mDatabase.getAccountDao().get(ids.get(i));
                                otherAccount.setBalance(BigDecimal.valueOf(mDatabase.getAccountDao().getBalance(otherAccount.getId())));
                                mDatabase.getAccountDao().update(otherAccount);
                            }
                            //Clearing "Review" data
                            Activity activity = getActivity();
                            if (activity != null) {
                                PreferencesHelper.resetReview(activity);
                                WidgetHelper.updateAccountsBalanceWidgets(activity);
                            }
                        })
                        .setNegativeButton(R.string.dialog_cancel, null)
                        .setCancelable(true)
                        .setMessage(String.format(getString(R.string.account_delete_message), account.getName()))
                        .show();
                return true;
        }
        return super.onContextItemSelected(item);
    }

    @Override
    public boolean onBackPressed() {
        if (getView() != null) {
            FloatingActionButton button = getView().findViewById(R.id.account_list_reorder_apply);
            if (button.getVisibility() == View.VISIBLE) {
                reorderAccount(false);
                return false;
            }
        }
        return true;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        ScannerHelper.processScanResult(this, requestCode, resultCode, data);
    }

    private class AccountHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private ImageView mImageView;
        private TextView mNameTextView;
        private TextView mTypeTextView;
        private TextView mStatusTextView;
        TextView mBalanceTextView;
        Account mAccount;
        Currency mCurrency;
        private ImageView mReorderImageView;

        AccountHolder(LayoutInflater inflater, ViewGroup parent) {
            this(inflater.inflate(R.layout.list_item_account, parent, false));
        }

        AccountHolder(View view) {
            super(view);

            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
            mImageView = itemView.findViewById(R.id.account_image);
            mNameTextView = itemView.findViewById(R.id.account_name);
            mTypeTextView = itemView.findViewById(R.id.account_type);
            mStatusTextView = itemView.findViewById(R.id.account_closed);
            mBalanceTextView = itemView.findViewById(R.id.account_balance);
            mReorderImageView = itemView.findViewById(R.id.account_reorder);
        }

        public void bind(Account account, Currency currency, boolean reorder) {
            mAccount = account;
            mCurrency = currency;
            if (mAccount.hasImage() && mAccount.getImage() != null) {
                Bitmap bmp = BitmapFactory.decodeByteArray(mAccount.getImage(), 0,
                        mAccount.getImage().length);
                mImageView.setImageBitmap(bmp);
            } else {
                switch (mAccount.getType()) {
                    case BankAccount:
                        mImageView.setImageResource(R.drawable.account_type_bankaccount);
                        break;
                    case Cash:
                        mImageView.setImageResource(R.drawable.account_type_cash);
                        break;
                    case Credit:
                        mImageView.setImageResource(R.drawable.account_type_bankloan);
                        break;
                    case CreditCard:
                    case DebitCard:
                        mImageView.setImageResource(R.drawable.account_type_card);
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
            mStatusTextView.setVisibility(mAccount.isOpen() ? View.GONE : View.VISIBLE);
            mNameTextView.setText(mAccount.getName());
            if (mAccount.getBalance() == null) {
                mAccount.setBalance(BigDecimal.valueOf(
                        mDatabase.getAccountDao().getBalance(mAccount.getId())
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
            if (getContext() != null) {
                if (mAccount.getBalance().setScale(Math.max(mCurrency.getDigits(), 1) * 2, RoundingMode.HALF_UP).compareTo(BigDecimal.ZERO) < 0) {

                    mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountNegativeBalance));
                } else {
                    mBalanceTextView.setTextColor(getColor(getContext(), R.color.accountPositiveBalance));
                }
            }
            mReorderImageView.setVisibility(reorder ? View.VISIBLE : View.GONE);
        }

        @Override
        public void onClick(View view) {
            if (getContext() != null) {
                //updating last used account
                SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
                preferences.edit().putInt(PreferencesHelper.LAST_USED_ACCOUNT_ID, mAccount.getId()).apply();
                //launching account details
                Intent intent = AccountDetailsActivity.newIntent(getContext(), mAccount.getId());
                startActivity(intent);
            }
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_account_item, contextMenu);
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
        public void bind(Account account, Currency currency, boolean reorder) {
            super.bind(account, currency, reorder);

            mBalanceTextView.setText(mCurrency.amountToText(mAccount.getBalance().abs()));
            mBalanceTextView.setVisibility(View.VISIBLE);
            if (mAccount.getBalance().compareTo(BigDecimal.ZERO) > 0) {
                mBalanceCaption.setText(R.string.account_loan_owes_you);
            } else if (mAccount.getBalance().compareTo(BigDecimal.ZERO) < 0) {
                mBalanceCaption.setText(R.string.account_loan_you_owe);
            } else {
                mBalanceCaption.setText(R.string.dialog_ok);
                mBalanceTextView.setVisibility(View.GONE);
            }
        }
    }

    private class DebitCardAccountHolder extends AccountHolder {
        private TextView availableTitleTextView;
        private TextView availableValueTextView;

        DebitCardAccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_account_debit_card, parent, false));

            availableTitleTextView = itemView.findViewById(R.id.available_title);
            availableValueTextView = itemView.findViewById(R.id.available_value);
        }

        @Override
        public void bind(Account account, Currency currency, boolean reorder) {
            super.bind(account, currency, reorder);

            if (StringUtils.isEmpty(account.getAdditioanlInfo())) {
                availableTitleTextView.setVisibility(View.GONE);
                availableValueTextView.setVisibility(View.GONE);
            } else {
                StringTokenizer tokens = new StringTokenizer(account.getAdditioanlInfo(), "&");
                BigDecimal overdraft = null;
                while (tokens.hasMoreTokens()) {
                    StringTokenizer tokenPairs = new StringTokenizer(tokens.nextToken(), "=");
                    if (tokenPairs.hasMoreTokens()) {
                        String name = tokenPairs.nextToken();
                        if (!tokenPairs.hasMoreElements() || StringUtils.isEmpty(name)) {
                            continue;
                        }
                        String value = tokenPairs.nextToken();
                        if (name.toLowerCase().compareTo("overdraft") == 0) {
                            overdraft = BigDecimal.valueOf(Double.parseDouble(value));
                        }
                    }
                }
                if (overdraft != null && overdraft.compareTo(BigDecimal.ZERO) != 0) {
                    availableTitleTextView.setVisibility(View.VISIBLE);
                    availableValueTextView.setVisibility(View.VISIBLE);
                    overdraft = overdraft.add(account.getBalance() != null ? account.getBalance() : BigDecimal.ZERO);
                    availableValueTextView.setText(currency.amountToText(overdraft));
                } else {
                    availableTitleTextView.setVisibility(View.GONE);
                    availableValueTextView.setVisibility(View.GONE);
                }
            }
        }
    }

    private class CreditCardAccountHolder extends AccountHolder {
        private TextView availableTitleTextView;
        private TextView availableValueTextView;

        CreditCardAccountHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_account_debit_card, parent, false));

            availableTitleTextView = itemView.findViewById(R.id.available_title);
            availableValueTextView = itemView.findViewById(R.id.available_value);
        }

        @Override
        public void bind(Account account, Currency currency, boolean reorder) {
            super.bind(account, currency, reorder);

            if (StringUtils.isEmpty(account.getAdditioanlInfo())) {
                availableTitleTextView.setVisibility(View.GONE);
                availableValueTextView.setVisibility(View.GONE);
            } else {
                StringTokenizer tokens = new StringTokenizer(account.getAdditioanlInfo(), "&");
                BigDecimal overdraft = null;
                while (tokens.hasMoreTokens()) {
                    StringTokenizer tokenPairs = new StringTokenizer(tokens.nextToken(), "=");
                    if (tokenPairs.hasMoreTokens()) {
                        String name = tokenPairs.nextToken();
                        if (!tokenPairs.hasMoreElements() || StringUtils.isEmpty(name)) {
                            continue;
                        }
                        String value = tokenPairs.nextToken();
                        if (name.toLowerCase().compareTo("overdraft") == 0) {
                            overdraft = BigDecimal.valueOf(Double.parseDouble(value));
                        }
                    }
                }
                if (overdraft != null && overdraft.compareTo(BigDecimal.ZERO) != 0) {
                    availableTitleTextView.setVisibility(View.VISIBLE);
                    availableValueTextView.setVisibility(View.VISIBLE);
                    overdraft = overdraft.add(account.getBalance() != null ? account.getBalance() : BigDecimal.ZERO);
                    availableValueTextView.setText(currency.amountToText(overdraft));
                } else {
                    availableTitleTextView.setVisibility(View.GONE);
                    availableValueTextView.setVisibility(View.GONE);
                }
            }
        }
    }

    private class AccountAdapter extends RecyclerView.Adapter<AccountHolder> implements AccountTouchHelper.ActionCompletionContract {
        private List<Account> mAccounts = new ArrayList<>();
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
        private boolean reorder;
        private ItemTouchHelper touchHelper;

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
                if (getContext() != null) {
                    boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                    currency.setPreserveDecimals(preserveDecimals);
                }
                mCurrencies.put(account.getCurrencyId(), currency);
            }
            holder.bind(account, currency, reorder);
            holder.mReorderImageView.setOnLongClickListener(v -> true);
            holder.mReorderImageView.setOnTouchListener((view, motionEvent) -> {
                if (motionEvent.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    touchHelper.startDrag(holder);
                }
                return false;
            });
        }

        @NonNull
        @Override
        public AccountHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            AccountHolder viewHolder;
            switch (AccountType.fromInt(viewType)) {
                case Loan:
                    viewHolder = new LoanAccountHolder(layoutInflater, parent);
                    break;
                case DebitCard:
                    viewHolder = new DebitCardAccountHolder(layoutInflater, parent);
                    break;
                default:
                    viewHolder = new AccountHolder(layoutInflater, parent);
                    break;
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
//            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(accounts, mAccounts));
//            diffResult.dispatchUpdatesTo(this);
//            mAccounts = accounts;

            mAccounts.clear();
            mAccounts.addAll(accounts);
            notifyDataSetChanged();
        }

        @Override
        public void onViewMoved(int oldPosition, int newPosition) {
            Account target = mAccounts.get(oldPosition);
            mAccounts.remove(oldPosition);
            mAccounts.add(newPosition, target);
            notifyItemMoved(oldPosition, newPosition);
        }

        @Override
        public void onViewSwiped(int position) {

        }

        void setTouchHelper(ItemTouchHelper touchHelper) {
            this.touchHelper = touchHelper;
        }

        void setReorderMode(boolean reorder) {
            this.reorder = reorder;
            notifyDataSetChanged();
        }

//        private class MyDiffCallback extends DiffUtil.Callback{
//
//            List<Account> oldAccounts;
//            List<Account> newAccounts;
//
//            MyDiffCallback(List<Account> newItems, List<Account> oldItems) {
//                this.newAccounts = newItems;
//                this.oldAccounts = oldItems;
//            }
//
//            @Override
//            public int getOldListSize() {
//                return oldAccounts != null ? oldAccounts.size() : 0;
//            }
//
//            @Override
//            public int getNewListSize() {
//                return newAccounts != null ? newAccounts.size() : 0;
//            }
//
//            @Override
//            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
//                return oldAccounts.get(oldItemPosition).getId() == newAccounts.get(newItemPosition).getId();
//            }
//
//            @Override
//            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
//                return oldAccounts.get(oldItemPosition).equals(newAccounts.get(newItemPosition));
//            }
//
//            @Nullable
//            @Override
//            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
//                //you can return particular field for changed item.
//                return super.getChangePayload(oldItemPosition, newItemPosition);
//            }
//
//        }

    }

    private static class AccountTouchHelper extends ItemTouchHelper.Callback {

        private ActionCompletionContract contract;

        AccountTouchHelper(ActionCompletionContract contract) {
            this.contract = contract;
        }

        @Override
        public int getMovementFlags(@NonNull RecyclerView recyclerView,
                                    @NonNull RecyclerView.ViewHolder viewHolder) {
            int dragFlags = ItemTouchHelper.UP | ItemTouchHelper.DOWN;
            int swipeFlags = 0;//ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT;
            return makeMovementFlags(dragFlags, swipeFlags);
        }

        @Override
        public boolean onMove(@NonNull RecyclerView recyclerView,
                              @NonNull RecyclerView.ViewHolder viewHolder,
                              @NonNull RecyclerView.ViewHolder target) {
            contract.onViewMoved(viewHolder.getAdapterPosition(), target.getAdapterPosition());
            return true;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            contract.onViewSwiped(viewHolder.getAdapterPosition());
        }

        @Override
        public boolean isLongPressDragEnabled() {
            return false;
        }

        @Override
        public void onChildDraw(@NonNull Canvas canvas,
                                @NonNull RecyclerView recyclerView,
                                @NonNull RecyclerView.ViewHolder viewHolder,
                                float dX,
                                float dY,
                                int actionState,
                                boolean isCurrentlyActive) {
            if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                float alpha = 1 - (Math.abs(dX) / recyclerView.getWidth());
                viewHolder.itemView.setAlpha(alpha);
            }
            super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
        }

        public interface ActionCompletionContract {
            void onViewMoved(int oldPosition, int newPosition);

            void onViewSwiped(int position);
        }

    }

}
