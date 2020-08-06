package ru.alexeystarchikov.moneywallet.Accounts;

import android.animation.Animator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Point;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.ActivityResultRegistry;
import androidx.activity.result.contract.ActivityResultContract;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.eventbus.EventBus;
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.AccountType;
import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.Project;
import ru.alexeystarchikov.moneywallet.models.Receiver;
import ru.alexeystarchikov.moneywallet.models.Split;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum;
import ru.alexeystarchikov.moneywallet.OnBackPressed;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.MyStableIdKeyProvider;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.TransactionActivity;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountDetailsViewModel;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class AccountDetailsFragment extends Fragment implements OnBackPressed {
    private static final String ARG_ACCOUNT_ID = "ACCOUNT_ID";

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    @Inject
    EventBus eventBus;
    @BindView(R.id.account_details_transaction_recycler_view)
    RecyclerView recyclerView;
    @BindView(R.id.account_details_toolbar)
    Toolbar toolbar;
    @BindView(R.id.account_details_new_transaction)
    FloatingActionButton fab;
    @BindView(R.id.account_details_no_transactions)
    TextView noTransactionTextView;

    private Snackbar snackbar;

    private TransactionAdapter adapter;
    private Account mAccount;
    private Currency mCurrency;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private Menu optionsMenu;
    private AccountDetailsViewModel mViewModel;
    private SelectionTracker<Long> tracker;
    private boolean selectionMode = false;
    private boolean searchActive = false;
    private LifecycleObserver observer;

    public AccountDetailsFragment() {
        // Required empty public constructor
    }

    public static AccountDetailsFragment newInstance(int accountId) {
        AccountDetailsFragment fragment = new AccountDetailsFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = new ViewModelProvider(getActivity(), mViewModelFactory).get(AccountDetailsViewModel.class);
            if (getArguments() != null) {
                int accountId = getArguments().getInt(ARG_ACCOUNT_ID);
                mViewModel.setAccountId(accountId);
            } else {
                getActivity().onBackPressed();
            }
            observer = new LifecycleObserver(
                    getActivity().getActivityResultRegistry(),
                    changed -> {
                        if (changed)
                            adapter.clearBalance();
                    }
            );
            getLifecycle().addObserver(observer);
        }

        Activity activity = getActivity();
        if (activity != null) {
            activity.setTitle(null);

            if (getArguments() != null) {
                int accountId = getArguments().getInt(ARG_ACCOUNT_ID);
                mAccount = mDatabase
                        .getAccountDao()
                        .get(accountId);
                if (mAccount == null) {
                    mAccount = mDatabase.getAccountDao().first();
                }
                mCurrency = mDatabase
                        .getCurrencyDao()
                        .get(mAccount.getCurrencyId());
                boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(activity).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                mCurrency.setPreserveDecimals(preserveDecimals);
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        mLastFilterState = "";
    }

    private Unbinder mUnbinder;
    @BindView(R.id.account_details_name)
    TextView accountNameTextView;
    @BindView(R.id.account_details_balance)
    TextView balanceTextView;
    @BindView(R.id.account_details_confirmed_balance_layout)
    LinearLayout confirmedBalanceLayout;
    @BindView(R.id.account_confirmed_balance)
    TextView confirmedBalanceTextView;
    @BindView(R.id.account_details_memo)
    TextView memoTextView;
    @BindView(R.id.clayout)
    View clayout;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        View view = inflater.inflate(R.layout.fragment_account_details, container, false);
        mUnbinder = ButterKnife.bind(this, view);

        bindView(view);

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mViewModel.filter().observe(getViewLifecycleOwner(), filter -> {
            String query = "";
            if (optionsMenu != null) {
                MenuItem item = optionsMenu.findItem(R.id.account_details_menu_search);
                if (item != null) {
                    SearchView searchView = (SearchView) item.getActionView();
                    if (searchView != null) {
                        query = searchView.getQuery().toString();
                    }
                }
            }
            updateUI(query, filter);
        });
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        if (compositeDisposable != null) {
            compositeDisposable.dispose();
        }
        super.onDestroy();
    }

    @OnClick(R.id.account_details_new_transaction)
    void newTransactionClick() {
        Intent transactionIntent = TransactionActivity.newIntentForAccount(getContext(), mAccount.getId());
        startActivity(transactionIntent);
    }

    private void bindView(View view) {
        //Setting toolbar
        final AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            activity.setSupportActionBar(toolbar);
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(activity));

        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE)
                    showFAB(fab);
                super.onScrollStateChanged(recyclerView, newState);
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 || dy < 0 && fab.isShown())
                    hideFAB(fab);
            }
        });

        if (mAccount.getType() == AccountType.BankAccount ||
                mAccount.getType() == AccountType.CreditCard ||
                mAccount.getType() == AccountType.DebitCard) {
            confirmedBalanceLayout.setVisibility(View.VISIBLE);
            mDatabase.getAccountDao().getConfirmedBalance(mAccount.getId()).removeObservers(getViewLifecycleOwner());
            mDatabase.getAccountDao().getConfirmedBalance(mAccount.getId()).observe(
                    getViewLifecycleOwner(),
                    confirmedBalance -> confirmedBalanceTextView.setText(mCurrency.amountToText(BigDecimal.valueOf(confirmedBalance)))
            );
        } else {
            confirmedBalanceLayout.setVisibility(View.GONE);
        }

        mDatabase.getAccountDao().getLive(mAccount.getId()).removeObservers(getViewLifecycleOwner());
        mDatabase.getAccountDao().getLive(mAccount.getId())
                .observe(getViewLifecycleOwner(), account ->
                {
                    if (account == null)
                        return;

                    mAccount = account;
                    adapter.setAccount(account);
                    mCurrency = mDatabase.getCurrencyDao().get(mAccount.getCurrencyId());
                    if (getContext() != null) {
                        boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                        mCurrency.setPreserveDecimals(preserveDecimals);
                    }

                    ImageView imageView = view.findViewById(R.id.account_details_image);
                    if (mAccount.hasImage() && mAccount.getImage() != null) {
                        Bitmap bmp = BitmapFactory.decodeByteArray(mAccount.getImage(), 0,
                                mAccount.getImage().length);
                        imageView.setImageBitmap(bmp);
                    } else {
                        switch (mAccount.getType()) {
                            case BankAccount:
                                imageView.setImageResource(R.drawable.account_type_bankaccount);
                                break;
                            case Cash:
                                imageView.setImageResource(R.drawable.account_type_cash);
                                break;
                            case Credit:
                                imageView.setImageResource(R.drawable.account_type_bankloan);
                                break;
                            case CreditCard:
                            case DebitCard:
                                imageView.setImageResource(R.drawable.account_type_card);
                                break;
                            case Investments:
                                imageView.setImageResource(R.drawable.account_type_investments);
                                break;
                            case Loan:
                                imageView.setImageResource(R.drawable.account_type_loan);
                                break;
                            case Other:
                                imageView.setImageResource(R.drawable.account_type_other);
                                break;
                            default:
                                imageView.setImageResource(android.R.color.transparent);
                                break;
                        }
                    }

                    boolean searchModeActive = false;
                    if (optionsMenu != null) {
                        SearchView searchView = (SearchView) optionsMenu.findItem(R.id.account_details_menu_search).getActionView();
                        searchModeActive = !searchView.isIconified();
                    }

                    Display display = getActivity().getWindowManager().getDefaultDisplay();
                    Point size = new Point();
                    display.getSize(size);
                    int px = (int) TypedValue.applyDimension(
                            TypedValue.COMPLEX_UNIT_DIP,
                            24 * 4 + 8 * 6 + 24 + 8 + 4 + 44,
                            getResources().getDisplayMetrics()
                    );
                    accountNameTextView.setMaxWidth(size.x - px);
                    accountNameTextView.setText(searchModeActive ? null : mAccount.getName());

                    if (mAccount.getBalance() == null) {
                        mAccount.setBalance(mDatabase.getAccountDao().getBalance(mAccount.getId()));
                    }
                    BigDecimal balance = mDatabase.getAccountDao().getBalance(mAccount.getId());
                    if (mAccount.getBalance() == null || mAccount.getBalance().compareTo(balance) != 0) {
                        mAccount.setBalance(balance);
                        mDatabase.getAccountDao().update(mAccount);
                        return;
                    }
                    balanceTextView.setText(searchModeActive ? null : getBalanceText());

                    if (account.getDescription() != null && account.getDescription().trim().length() > 0) {
                        memoTextView.setVisibility(View.VISIBLE);
                        memoTextView.setText(account.getDescription().trim());
                    } else {
                        memoTextView.setVisibility(View.GONE);
                    }
                });
    }

    private String mLastFilterState;

    private void updateUI(String searchText, TransactionFilterModeEnum filter) {
        String filterState = filter.toString() + "_" + searchText;
        if (!StringUtils.textChanged(mLastFilterState, filterState)) {
            return;
        }
        mLastFilterState = filterState;

        //Getting list of transactions and initializing RecyclerView
        if (adapter != null && adapter.transactionsList != null) {
            adapter.transactionsList.removeObservers(getViewLifecycleOwner());
        }
        adapter = new TransactionAdapter(getContext(), mDatabase, searchText, filter,
                id -> {
                    if (!selectionMode) {
                        observer.editTransaction((int) id);
                    }
                },
                id -> {
                    if (!selectionMode) {
                        selectionMode = true;
                        tracker.select(id);
                    }
                },
                mAccount
        );
        adapter.transactionsList.observe(getViewLifecycleOwner(), pagedList -> {
            selectionMode = false;
            updateSelectionMode();
            adapter.setPagedList(pagedList);
//            noTransactionTextView.setVisibility(pagedList.isEmpty()
//                    ? View.VISIBLE
//                    : View.GONE);
        });
        recyclerView.setAdapter(adapter);

        tracker = new SelectionTracker.Builder<>(
                "mySelection",
                recyclerView,
                new MyStableIdKeyProvider(recyclerView),
                new ItemDetailsLookup<Long>() {
                    @Nullable
                    @Override
                    public ItemDetails<Long> getItemDetails(@NonNull MotionEvent e) {
                        View view = recyclerView.findChildViewUnder(e.getX(), e.getY());
                        if (view != null) {
                            RecyclerView.ViewHolder vh = recyclerView.getChildViewHolder(view);
                            if (vh != null) {
                                return new ItemDetailsLookup.ItemDetails<Long>() {
                                    @Override
                                    public int getPosition() {
                                        return vh.getBindingAdapterPosition();
                                    }

                                    @Override
                                    public Long getSelectionKey() {
                                        return vh.getItemId();
                                    }
                                };
                            }
                        }
                        return null;
                    }
                },
                StorageStrategy.createLongStorage()
        ).withSelectionPredicate(new SelectionTracker.SelectionPredicate<Long>() {
            @Override
            public boolean canSetStateForKey(@NonNull Long key, boolean nextState) {
                return selectionMode;
            }

            @Override
            public boolean canSetStateAtPosition(int position, boolean nextState) {
                return selectionMode;
            }

            @Override
            public boolean canSelectMultiple() {
                return true;
            }
        }).build();
        tracker.addObserver(new SelectionTracker.SelectionObserver<Long>() {
            @Override
            public void onItemStateChanged(@NonNull Long key, boolean selected) {
                if (!tracker.hasSelection()) {
                    selectionMode = false;
                }
                updateSelectionMode();
            }
        });
        adapter.setTracker(tracker);
        if (!StringUtils.isEmpty(searchText) || filter != TransactionFilterModeEnum.None) {
            mDatabase.getTransactionDao().getSumForAccount(mAccount.getId(), searchText, filter).observe(getViewLifecycleOwner(), amount -> {
                String text = getString(R.string.transactions_filter_total_sum, mCurrency.amountToText(amount));
                if (snackbar == null)
                    snackbar = Snackbar.make(clayout, text, Snackbar.LENGTH_INDEFINITE);
//                        .setAction(R.string.transactions_filter_hide_total_sum, view -> snackbar.dismiss());
                else
                    snackbar.setText(text);
                snackbar.show();
            });
        } else if (snackbar != null) {
            snackbar.dismiss();
        }
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_account_details, menu);
        optionsMenu = menu;

        SearchView searchView = (SearchView) menu.findItem(R.id.account_details_menu_search).getActionView();
        changeSearchViewTextColor(searchView);
        menu.findItem(R.id.account_details_menu_search).setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem item) {
                searchActive = true;
                updateSelectionMode();
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                searchActive = false;
                updateSelectionMode();
                return true;
            }
        });
        compositeDisposable.add(RxSearchView.queryTextChangeEvents(searchView)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        searchText -> {
                            TransactionFilterModeEnum filterMode = mViewModel.filter().getValue();
                            updateUI(searchText, filterMode != null ? filterMode : TransactionFilterModeEnum.None);
                        },
                        error -> {
                        },
                        () -> {
                            TransactionFilterModeEnum filterMode = mViewModel.filter().getValue();
                            updateUI("", filterMode != null ? filterMode : TransactionFilterModeEnum.None);
                        }
                ));

        mViewModel.filter().removeObservers(this);
        mViewModel.filter().observe(this, filter -> {
            switch (filter) {
                case None:
                    optionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_none_white_24dp);
                    optionsMenu.findItem(R.id.menu_filter_none).setChecked(true);
                    break;
                case NotConfirmedOnly:
                    optionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_not_confirmed_white_24dp);
                    optionsMenu.findItem(R.id.menu_filter_not_confirmed).setChecked(true);
                    break;
                case ConfirmedOnly:
                    optionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_confirmed_white_24dp);
                    optionsMenu.findItem(R.id.menu_filter_confirmed).setChecked(true);
                    break;
                case ExcludeTransfers:
                    optionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_no_transfers_white_24dp);
                    optionsMenu.findItem(R.id.menu_filter_no_transfers).setChecked(true);
                    break;
                case Incomes:
                    optionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_arrow_income_24dp);
                    optionsMenu.findItem(R.id.menu_filter_incomes).setChecked(true);
                    break;
                case Expenses:
                    optionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_arrow_expense_24dp);
                    optionsMenu.findItem(R.id.menu_filter_expenses).setChecked(true);
                    break;
            }
        });
    }

    private void changeSearchViewTextColor(View view) {
        if (view != null) {
            if (view instanceof TextView && getContext() != null) {
                TypedArray themeArray = getContext().getTheme().obtainStyledAttributes(new int[]{android.R.attr.textColorPrimaryInverse});
                try {
                    int index = 0;
                    int defaultColourValue = 0;
                    int editTextColour = themeArray.getColor(index, defaultColourValue);
                    ((TextView) view).setTextColor(editTextColour);
                } finally {
                    themeArray.recycle();
                }
            } else if (view instanceof ViewGroup) {
                ViewGroup viewGroup = (ViewGroup) view;
                for (int i = 0; i < viewGroup.getChildCount(); i++) {
                    changeSearchViewTextColor(viewGroup.getChildAt(i));
                }
            }
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (getContext() != null && getActivity() != null) {
            switch (item.getItemId()) {
                case R.id.account_details_match_balance:
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.account_details_match_balance)
                            .setMessage(R.string.account_details_match_balance_description)
                            .setCancelable(false)
                            .setPositiveButton(R.string.account_details_match_balance, (dialog, which) -> {
                                //Ask for amount
                                BigDecimal amount = mDatabase.getAccountDao().getBalance(mAccount.getId());
                                amount = amount
                                        .scaleByPowerOfTen(mCurrency.getDigits());
                                amount = amount
                                        .round(new MathContext(Integer.toString(amount.abs().intValue()).length(), RoundingMode.HALF_EVEN))
                                        .scaleByPowerOfTen(-mCurrency.getDigits());
                                AmountDialogFragment amountDialog = AmountDialogFragment.newInstance(amount, mCurrency, amount.compareTo(BigDecimal.ZERO) < 0);
                                amountDialog.setAmountDialogListener(balance -> {
                                    BigDecimal accountBalance = mDatabase.getAccountDao().getBalance(mAccount.getId());
                                    BigDecimal difference = balance.subtract(accountBalance);
                                    BigDecimal diff = difference
                                            .scaleByPowerOfTen(mCurrency.getDigits())
                                            .abs();
                                    if (diff.compareTo(BigDecimal.ONE) > 0) {
                                        new AlertDialog.Builder(getContext())
                                                .setTitle(R.string.account_details_matching_balance)
                                                .setMessage(String.format(getString(R.string.account_details_matching_balance_create_transaction), mCurrency.amountToText(difference), mAccount.getName(), mCurrency.amountToText(balance)))
                                                .setNegativeButton(R.string.dialog_no, null)
                                                .setPositiveButton(R.string.dialog_yes, (dialog1, which1) -> {
                                                    mAccount.setBalance(accountBalance.add(difference));
                                                    mDatabase.getAccountDao().update(mAccount);

                                                    Transaction transaction = new Transaction();
                                                    transaction.setAmount(difference);
                                                    transaction.setAccountId(mAccount.getId());
                                                    transaction.setConfirmed(true);
                                                    transaction.setDate(Calendar.getInstance(Locale.getDefault()).getTime());
                                                    transaction.setMemo(getString(R.string.account_details_matching_balance));
                                                    mDatabase.getTransactionDao().add(transaction);

                                                    WidgetHelper.updateAllWidgets(getActivity());

                                                    TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
                                                    eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(null, newTransactionNotification));
                                                })
                                                .setCancelable(false)
                                                .show();
                                    } else {
                                        new AlertDialog.Builder(getContext())
                                                .setTitle(R.string.account_details_matching_balance)
                                                .setMessage(String.format(getString(R.string.account_details_matching_balance_nothing_to_match), mCurrency.amountToText(balance), mAccount.getName(), mCurrency.amountToText(mAccount.getBalance())))
                                                .setNeutralButton(R.string.dialog_no, (dialog1, which1) -> {
                                                })
                                                .setCancelable(false)
                                                .show();
                                    }
                                });
                                if (getActivity() != null) {
                                    amountDialog.show(getActivity().getSupportFragmentManager(), "InitialBalanceEditDialog");
                                }
                            })
                            .setNegativeButton(R.string.dialog_no, (dialog, which) -> {
                            })
                            .show();
                    return true;
                case R.id.account_details_menu_edit:
                    Intent accountEditIntent = AccountEditActivity.newIntent(getContext(), mAccount.getId());
                    startActivity(accountEditIntent);
                    return true;
                case R.id.account_details_menu_delete:
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.account_delete_title)
                            .setPositiveButton(R.string.account_delete_button_yes, (dialogInterface, what) -> {
                                List<Integer> ids = mDatabase.getAccountDao().getRelatedAccounts(mAccount.getId());
                                mDatabase.getAccountDao().remove(mAccount);
                                for (int i = 0; i < ids.size(); ++i) {
                                    Account otherAccount = mDatabase.getAccountDao().get(ids.get(i));
                                    if (otherAccount != null) {
                                        otherAccount.setBalance(mDatabase.getAccountDao().getBalance(otherAccount.getId()));
                                        mDatabase.getAccountDao().update(otherAccount);
                                    }
                                }
                                //Clearing "Review" data
                                PreferencesHelper.resetReview(getActivity());
                                getActivity().onBackPressed();
                            })
                            .setNegativeButton(R.string.dialog_cancel, null)
                            .setCancelable(true)
                            .setMessage(String.format(getString(R.string.account_delete_message), mAccount.getName()))
                            .show();
                    return true;
                case R.id.menu_filter_none:
                    mViewModel.setFilter(TransactionFilterModeEnum.None);
                    return true;
                case R.id.menu_filter_not_confirmed:
                    mViewModel.setFilter(TransactionFilterModeEnum.NotConfirmedOnly);
                    return true;
                case R.id.menu_filter_confirmed:
                    mViewModel.setFilter(TransactionFilterModeEnum.ConfirmedOnly);
                    return true;
                case R.id.menu_filter_no_transfers:
                    mViewModel.setFilter(TransactionFilterModeEnum.ExcludeTransfers);
                    return true;
                case R.id.menu_filter_incomes:
                    mViewModel.setFilter(TransactionFilterModeEnum.Incomes);
                    return true;
                case R.id.menu_filter_expenses:
                    mViewModel.setFilter(TransactionFilterModeEnum.Expenses);
                    return true;
                case R.id.delete_transaction:
                    if (tracker.hasSelection() && getContext() != null) {
                        new AlertDialog.Builder(getContext())
                                .setTitle(R.string.transaction_delete_title)
                                .setMessage(getString(R.string.transaction_delete_several_message, tracker.getSelection().size()))
                                .setNegativeButton(R.string.dialog_no, null)
                                .setPositiveButton(R.string.budget_delete, (di, w) -> {
                                    int maxPosition = -1;
                                    for (long id : tracker.getSelection()) {
                                        Transaction transaction = mDatabase.getTransactionDao().get((int) id);
                                        if (transaction != null) { //Could be null since deleting transfers delete both transactions
                                            maxPosition = Math.max(maxPosition, deleteTransaction(transaction));
                                        }
                                    }
                                    adapter.waitForList(maxPosition - tracker.getSelection().size() + 1);
                                    tracker.clearSelection();

                                    Activity activity = getActivity();
                                    if (activity != null) {
                                        PreferencesHelper.resetReview(activity);
                                        WidgetHelper.updateAllWidgets(activity);
                                    }
                                })
                                .show();
                    }
                    return true;
                case R.id.confirm_transaction:
                    if (tracker.hasSelection() && getContext() != null) {
                        new AlertDialog.Builder(getContext())
                                .setTitle(R.string.transaction_confirm_title)
                                .setMessage(getString(R.string.transaction_confirm_several_message, tracker.getSelection().size()))
                                .setNegativeButton(R.string.dialog_no, null)
                                .setPositiveButton(R.string.transaction_confirm, (di, w) -> {
                                    TransactionDao transactionDao = mDatabase.getTransactionDao();
                                    for (long id : tracker.getSelection()) {
                                        Transaction transaction = transactionDao.get((int) id);
                                        if (transaction != null) {
                                            confirmTransaction(transaction);
                                        }
                                    }
                                    tracker.clearSelection();
                                })
                                .show();
                    }
                    return true;
                case R.id.duplicate_transaction:
                    if (!tracker.getSelection().isEmpty()) {
                        Intent transactionIntent = TransactionActivity.newIntent(getContext(), tracker.getSelection().iterator().next().intValue(), true);
                        startActivity(transactionIntent);
                        tracker.clearSelection();
                    }
                    return true;
                case R.id.change_receiver:
                    AppCompatActivity activity = (AppCompatActivity) getActivity();
                    if (activity != null) {
                        ReceiverSelectionDialogFragment fragment = ReceiverSelectionDialogFragment.newInstance(0, true);
                        fragment.setOnReceiverSelectionDialogListener(receiver ->
                                new AlertDialog.Builder(activity)
                                        .setTitle(R.string.transactions_change_receiver_title)
                                        .setMessage(getString(R.string.transactions_change_receiver_message, receiver.getName(), tracker.getSelection().size()))
                                        .setNegativeButton(R.string.dialog_cancel, null)
                                        .setPositiveButton(R.string.transactions_change_receiver, (di, w) -> {
                                            TransactionDao transactionDao = mDatabase.getTransactionDao();
                                            for (long id : tracker.getSelection()) {
                                                Transaction transaction = transactionDao.get((int) id);
                                                if (transaction != null) {
                                                    changeReceiverTransaction(transaction, receiver);
                                                }
                                            }
                                            tracker.clearSelection();
                                        })
                                        .show()
                        );
                        fragment.show(activity.getSupportFragmentManager(), "ChangeReceiver");
                    }
                    return true;
                case R.id.change_category:
                    activity = (AppCompatActivity) getActivity();
                    if (activity != null) {
                        CategorySelectionDialogFragment fragment = CategorySelectionDialogFragment.newInstance(0);
                        fragment.setOnCategorySelectionDialogListener(
                                new CategorySelectionDialogFragment.CategorySelectionDialogListener() {
                                    @Override
                                    public void onCategorySelected(Category category) {
                                        new AlertDialog.Builder(activity)
                                                .setTitle(R.string.transactions_change_category_title)
                                                .setMessage(getString(R.string.transactions_change_category_message, category.getFullName(), tracker.getSelection().size()))
                                                .setNegativeButton(R.string.dialog_cancel, null)
                                                .setPositiveButton(R.string.transactions_change_category, (di, w) -> {
                                                    TransactionDao transactionDao = mDatabase.getTransactionDao();
                                                    for (long id : tracker.getSelection()) {
                                                        Transaction transaction = transactionDao.get((int) id);
                                                        if (transaction != null) {
                                                            changeCategoryTransaction(transaction, category);
                                                        }
                                                    }
                                                    tracker.clearSelection();
                                                })
                                                .show();
                                    }

                                    @Override
                                    public void onAccountSelected(Account account) {

                                    }
                                }
                        );
                        fragment.show(activity.getSupportFragmentManager(), "ChangeCategory");
                    }
                    return true;
                case R.id.change_project:
                    activity = (AppCompatActivity) getActivity();
                    if (activity != null) {
                        ProjectSelectionDialogFragment fragment = ProjectSelectionDialogFragment.newInstance(0);
                        fragment.setOnProjectSelectionDialogListener(project ->
                                new AlertDialog.Builder(activity)
                                        .setTitle(R.string.transactions_change_project_title)
                                        .setMessage(getString(R.string.transactions_change_project_message, project.getFullName(), tracker.getSelection().size()))
                                        .setNegativeButton(R.string.dialog_cancel, null)
                                        .setPositiveButton(R.string.transactions_change_project, (di, w) -> {
                                            TransactionDao transactionDao = mDatabase.getTransactionDao();
                                            for (long id : tracker.getSelection()) {
                                                Transaction transaction = transactionDao.get((int) id);
                                                if (transaction != null) {
                                                    changeProjectTransaction(transaction, project);
                                                }
                                            }
                                            tracker.clearSelection();
                                        })
                                        .show()
                        );
                        fragment.show(activity.getSupportFragmentManager(), "ChangeProject");
                    }
                    return true;
                case R.id.remove_location:
                    activity = (AppCompatActivity) getActivity();
                    if (activity != null) {
                        new AlertDialog.Builder(activity)
                                .setTitle(R.string.transactions_remove_location_title)
                                .setMessage(getString(R.string.transactions_remove_location_message, tracker.getSelection().size()))
                                .setNegativeButton(R.string.dialog_cancel, null)
                                .setPositiveButton(R.string.transaction_remove_location, (di, w) -> {
                                    for (long id : tracker.getSelection()) {
                                        removeTransactionLocation((int) id);
                                    }
                                    tracker.clearSelection();
                                })
                                .show();
                    }
                    return true;
            }
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onBackPressed() {
        if (selectionMode) {
            selectionMode = false;
            tracker.clearSelection();
            return false;
        }
        return true;
    }

    private int deleteTransaction(Transaction transaction) {
        TransactionDao transactionDao = mDatabase.getTransactionDao();
        TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
        eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(oldTransactionNotification, null));
        Account account = mDatabase.getAccountDao().get(transaction.getAccountId());
        BigDecimal balance = mDatabase.getAccountDao().getBalance(transaction.getAccountId()).subtract(transaction.getAmount());
        account.setBalance(balance);
        mDatabase.getAccountDao().update(account);
        if (transaction.getOtherTransactionId() != null) {
            Transaction otherTransaction = transactionDao.get(transaction.getOtherTransactionId());
            if (otherTransaction == null) {
                //Creating stub object
                otherTransaction = new Transaction();
                otherTransaction.setAccountId(mDatabase.getAccountDao().all().get(0).getId());
                otherTransaction.setAmount(transaction.getAmount().negate());
            }
            account = mDatabase.getAccountDao().get(otherTransaction.getAccountId());
            balance = mDatabase.getAccountDao().getBalance(otherTransaction.getAccountId()).subtract(otherTransaction.getAmount());
            account.setBalance(balance);
            mDatabase.getAccountDao().update(account);
        }
        transactionDao.removeTransaction(transaction);
        return adapter.itemDeleted(transaction);
    }

    private void confirmTransaction(Transaction transaction) {
        TransactionDao transactionDao = mDatabase.getTransactionDao();
        TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
        transaction.setConfirmed(true);
        transactionDao.update(transaction);
        if (transaction.getOtherTransactionId() != null) {
            Transaction otherTransaction = transactionDao.get(transaction.getOtherTransactionId());
            if (otherTransaction != null) {
                otherTransaction.setConfirmed(true);
                transactionDao.update(otherTransaction);
            }
        }
        TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
        eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
    }

    private void changeReceiverTransaction(Transaction transaction, Receiver receiver) {
        if (transaction.getOtherTransactionId() == null) {
            TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            transaction.setReceiverId(receiver.getId());
            mDatabase.getTransactionDao().update(transaction);

            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
        }
    }

    private void changeCategoryTransaction(Transaction transaction, Category category) {
        if (transaction.getOtherTransactionId() == null) {
            TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);

            TransactionDao dao = mDatabase.getTransactionDao();
            if (dao.hasSplits(transaction.getId())) {
                //Updating split's project
                for (Split split : dao.getSplits(transaction.getId())) {
                    split.setCategoryId(category.getId());
                    dao.update(split);
                }
            } else {
                transaction.setCategoryId(category.getId());
                dao.update(transaction);
            }

            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
        }
    }

    private void changeProjectTransaction(Transaction transaction, Project project) {
        if (transaction.getOtherTransactionId() == null) {
            TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);

            TransactionDao dao = mDatabase.getTransactionDao();
            if (dao.hasSplits(transaction.getId())) {
                //Updating split's project
                for (Split split : dao.getSplits(transaction.getId())) {
                    split.setProjectId(project.getId());
                    dao.update(split);
                }
            } else {
                transaction.setProjectId(project.getId());
                dao.update(transaction);
            }

            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
        }
    }

    private void removeTransactionLocation(int transactionId) {
        TransactionDao dao = mDatabase.getTransactionDao();
        if (dao.hasLocation(transactionId)) {
            Transaction transaction = dao.get(transactionId);
            TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);

            dao.removeLocation(transactionId);
            if (transaction.getOtherTransactionId() != null) {
                dao.removeLocation(transaction.getOtherTransactionId());
            }

            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
        }
    }

    private void updateSelectionMode() {
        if (searchActive)
            accountNameTextView.setText(null);
        else
            accountNameTextView.setText(selectionMode
                    ? Integer.toString(tracker.getSelection().size())
                    : mAccount.getName()
            );
        if (searchActive)
            balanceTextView.setText(null);
        else
            balanceTextView.setText(selectionMode
                    ? mCurrency.amountToText(mDatabase.getTransactionDao().sumTransactionsForAccount(tracker.getSelection()))
                    : getBalanceText()
            );
        toolbar.setNavigationIcon(selectionMode ? R.drawable.ic_clear_white_24dp : R.drawable.ic_arrow_back_white_24dp);
        if (optionsMenu != null) {
            optionsMenu.findItem(R.id.list_transaction_menu_filter).setVisible(!selectionMode);
            optionsMenu.findItem(R.id.account_details_menu_search).setVisible(!selectionMode);
            optionsMenu.findItem(R.id.account_details_match_balance).setVisible(!selectionMode);
            optionsMenu.findItem(R.id.account_details_menu_edit).setVisible(!selectionMode);
            optionsMenu.findItem(R.id.account_details_menu_delete).setVisible(!selectionMode);

            optionsMenu.findItem(R.id.delete_transaction).setVisible(selectionMode);
            optionsMenu.findItem(R.id.confirm_transaction).setVisible(selectionMode);
            optionsMenu.findItem(R.id.duplicate_transaction).setVisible(tracker.getSelection().size() == 1);
            optionsMenu.findItem(R.id.change_receiver).setVisible(selectionMode);
            optionsMenu.findItem(R.id.change_category).setVisible(selectionMode);
            optionsMenu.findItem(R.id.change_project).setVisible(selectionMode);
            optionsMenu.findItem(R.id.remove_location).setVisible(selectionMode);
        }
    }

    private void showFAB(FloatingActionButton fab) {
        if (fab.getTag() != null) {
            fab.animate().cancel();//cancel all animations
            fab.setScaleX(0f);
            fab.setScaleY(0f);
            fab.setAlpha(0f);
            ((View) fab).setVisibility(View.VISIBLE);
            //values from support lib source code
            fab.animate().setDuration(200).scaleX(1).scaleY(1).alpha(1)
                    .setInterpolator(new LinearOutSlowInInterpolator())
                    .setListener(new Animator.AnimatorListener() {
                        @Override
                        public void onAnimationStart(Animator animation) {

                        }

                        @Override
                        public void onAnimationEnd(Animator animation) {
                            fab.setTag(null);
                        }

                        @Override
                        public void onAnimationCancel(Animator animation) {

                        }

                        @Override
                        public void onAnimationRepeat(Animator animation) {

                        }
                    });
        }
    }

    private void hideFAB(FloatingActionButton fab) {
        if (fab.getTag() == null) {
            fab.setTag(fab);
            fab.animate().cancel();//cancel all animations
            fab.setScaleX(1f);
            fab.setScaleY(1f);
            fab.setAlpha(1f);
            //values from support lib source code
            fab.animate().setDuration(200).scaleX(0).scaleY(0).alpha(0)
                    .setInterpolator(new LinearOutSlowInInterpolator())
                    .setListener(new Animator.AnimatorListener() {
                        @Override
                        public void onAnimationStart(Animator animation) {

                        }

                        @Override
                        public void onAnimationEnd(Animator animation) {
                            ((View) fab).setVisibility(View.INVISIBLE);
                        }

                        @Override
                        public void onAnimationCancel(Animator animation) {

                        }

                        @Override
                        public void onAnimationRepeat(Animator animation) {

                        }
                    });
        }
    }

    private String getBalanceText() {
        String amountText;
        BigDecimal balance = mAccount.getBalance();
        if (balance == null)
            balance = BigDecimal.ZERO;
        if (mAccount.getType() == AccountType.Loan) {
            amountText = mCurrency.amountToText(balance.abs());
            if (balance.compareTo(BigDecimal.ZERO) > 0) {
                amountText = getString(R.string.account_loan_owes_you) + " " + amountText;
            } else if (balance.compareTo(BigDecimal.ZERO) < 0) {
                amountText = getString(R.string.account_loan_you_owe) + " " + amountText;
            } else {
                amountText = getString(R.string.dialog_ok);
            }
        } else {
            amountText = mCurrency.amountToText(balance);
        }
        return amountText;
    }

    static class TransactionEditContract extends ActivityResultContract<Integer, Boolean> {
        @NonNull
        @Override
        public Intent createIntent(@NonNull Context context, Integer input) {
            return TransactionActivity.newIntent(context, input);
        }

        @Override
        public Boolean parseResult(int resultCode, @Nullable Intent intent) {
            return intent != null && intent.getBooleanExtra("Changed", false);
        }
    }

    static class LifecycleObserver implements DefaultLifecycleObserver {
        private ActivityResultRegistry registry;
        private ActivityResultCallback<Boolean> callback;
        private ActivityResultLauncher<Integer> launcher;

        LifecycleObserver(ActivityResultRegistry registry, ActivityResultCallback<Boolean> callback) {
            this.registry = registry;
            this.callback = callback;
        }

        @Override
        public void onCreate(@NonNull LifecycleOwner owner) {
            launcher = registry.register(this.getClass().getSimpleName() + ".AccountDetailsTransactionEdit", owner, new TransactionEditContract(), callback);
        }

        void editTransaction(int id) {
            launcher.launch(id);
        }
    }
}
