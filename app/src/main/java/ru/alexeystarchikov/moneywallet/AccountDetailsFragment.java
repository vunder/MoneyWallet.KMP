package ru.alexeystarchikov.moneywallet;

import android.animation.Animator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Point;
import android.os.Bundle;
import android.os.Handler;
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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.paging.LivePagedListBuilder;
import androidx.paging.PagedList;
import androidx.paging.PagedListAdapter;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.greenrobot.eventbus.EventBus;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Dictionary;
import java.util.Hashtable;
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
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionFilterModeEnum;
import ru.alexeystarchikov.moneywallet.RecyclerView.OnIdClickListener;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.MyStableIdKeyProvider;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;
import ru.alexeystarchikov.moneywallet.ViewModels.AccountDetailsViewModel;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

import static androidx.core.content.ContextCompat.getColor;
import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class AccountDetailsFragment extends Fragment implements OnBackPressed {

    private static final String ARG_ACCOUNT_ID = "ACCOUNT_ID";
    private static final int TRANSACTION_EDIT_CODE = 1;

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    @BindView(R.id.account_details_transaction_recycler_view)
    RecyclerView recyclerView;
    @BindView(R.id.account_details_toolbar)
    Toolbar toolbar;
    @BindView(R.id.account_details_new_transaction)
    FloatingActionButton fab;
    @BindView(R.id.account_details_no_transactions)
    TextView noTransactionTextView;
    private TransactionAdapter adapter;
    private Account mAccount;
    private Currency mCurrency;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private boolean hasSearch;
    private boolean hasFilter;
    private Menu optionsMenu;
    private AccountDetailsViewModel mViewModel;
    private SelectionTracker<Long> tracker;
    private boolean selectionMode = false;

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

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_account_details, container, false);
        mUnbinder = ButterKnife.bind(this, view);

        bindView(view);

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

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

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        if (requestCode == TRANSACTION_EDIT_CODE) {
            adapter.mBalanceList.clear();
            adapter.notifyDataSetChanged();
        }
        super.onActivityResult(requestCode, resultCode, data);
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

            final ActionBar actionBar = activity.getSupportActionBar();
            if (actionBar != null) {
                actionBar.setDisplayHomeAsUpEnabled(true);
            }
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
                        mAccount.setBalance(BigDecimal.valueOf(mDatabase.getAccountDao().getBalance(mAccount.getId())));
                    }
                    BigDecimal balance = BigDecimal.valueOf(mDatabase.getAccountDao().getBalance(mAccount.getId()));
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
        hasSearch = !StringUtils.isEmpty(searchText);
        hasFilter = filter != TransactionFilterModeEnum.None;

        String filterState = filter.toString() + "_" + searchText;
        if (!StringUtils.textChanged(mLastFilterState, filterState)) {
            return;
        }
        mLastFilterState = filterState;

        //Getting list of transactions and initializing RecyclerView
        if (adapter != null && adapter.transactionsList != null) {
            adapter.transactionsList.removeObservers(getViewLifecycleOwner());
        }
        adapter = new TransactionAdapter(getActivity(), mDatabase, searchText, filter,
                id -> {
                    if (!selectionMode) {
                        editTransaction((int) id);
                    }
                },
                id -> {
                    if (!selectionMode) {
                        selectionMode = true;
                        tracker.select(id);
                    }
                }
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
                                        return vh.getAdapterPosition();
                                    }

                                    @Override
                                    public Long getSelectionKey() {
                                        return vh.getItemId(); //(long) adapter.getCurrentList().get(vh.getAdapterPosition()).getId();
                                    }

//                                    @Override
//                                    public boolean inSelectionHotspot(@NonNull MotionEvent e) {
//                                        return selectionMode;
//                                    }
//
//                                    @Override
//                                    public boolean inDragRegion(@NonNull MotionEvent e) {
//                                        return false;
//                                    }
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
        tracker.addObserver(new SelectionTracker.SelectionObserver() {
            @Override
            public void onItemStateChanged(@NonNull Object key, boolean selected) {
                if (!tracker.hasSelection()) {
                    selectionMode = false;
                }
                updateSelectionMode();
            }
        });
        adapter.setTracker(tracker);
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
                accountNameTextView.setText(null);
                balanceTextView.setText(null);
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                accountNameTextView.setText(mAccount.getName());
                balanceTextView.setText(getBalanceText());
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
                case android.R.id.home:
                    if (getActivity() != null) {
                        getActivity().onBackPressed();
                    }
                    return true;
                case R.id.account_details_match_balance:
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.account_details_match_balance)
                            .setMessage(R.string.account_details_match_balance_description)
                            .setCancelable(false)
                            .setPositiveButton(R.string.account_details_match_balance, (dialog, which) -> {
                                //Ask for amount
                                BigDecimal amount = BigDecimal.valueOf(
                                        mDatabase.getAccountDao().getBalance(mAccount.getId())
                                );
                                amount = amount
                                        .scaleByPowerOfTen(mCurrency.getDigits());
                                amount = amount
                                        .round(new MathContext(Integer.toString(amount.abs().intValue()).length(), RoundingMode.HALF_EVEN))
                                        .scaleByPowerOfTen(-mCurrency.getDigits());
                                AmountDialogFragment amountDialog = AmountDialogFragment.newInstance(amount, mCurrency, amount.compareTo(BigDecimal.ZERO) < 0);
                                amountDialog.setAmountDialogListener(balance -> {
                                    BigDecimal accountBalance = BigDecimal.valueOf(
                                            mDatabase.getAccountDao().getBalance(mAccount.getId())
                                    );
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

                                                    WidgetHelper.updateWidgets(getActivity());

                                                    TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
                                                    EventBus.getDefault().post(new TransactionNotificationPair(null, newTransactionNotification));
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
                                        otherAccount.setBalance(BigDecimal.valueOf(mDatabase.getAccountDao().getBalance(otherAccount.getId())));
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
                                        WidgetHelper.updateWidgets(activity);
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
                        ReceiverSelectionDialogFragment fragment = ReceiverSelectionDialogFragment.newInstance(0);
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

    private void editTransaction(int id) {
        Intent transactionIntent = TransactionActivity.newIntent(getContext(), id);
        startActivity(transactionIntent);
    }

    private int deleteTransaction(Transaction transaction) {
        TransactionDao transactionDao = mDatabase.getTransactionDao();
        TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
        EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, null));
        Account account = mDatabase.getAccountDao().get(transaction.getAccountId());
        BigDecimal balance = BigDecimal.valueOf(
                mDatabase.getAccountDao().getBalance(transaction.getAccountId())
        ).subtract(transaction.getAmount());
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
            balance = BigDecimal.valueOf(
                    mDatabase.getAccountDao().getBalance(otherTransaction.getAccountId())
            ).subtract(otherTransaction.getAmount());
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
        EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
    }

    private void changeReceiverTransaction(Transaction transaction, Receiver receiver) {
        if (transaction.getOtherTransactionId() == null) {
            TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            transaction.setReceiverId(receiver.getId());
            mDatabase.getTransactionDao().update(transaction);

            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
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
            EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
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
            EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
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
            EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
        }
    }

    private void updateSelectionMode() {
        accountNameTextView.setText(selectionMode
                ? Integer.toString(tracker.getSelection().size())
                : mAccount.getName()
        );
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

    private class TransactionHolder extends RecyclerView.ViewHolder {
        private Transaction transaction;
        private ImageView selectionImageView;
        private TextView mDateTextView;
        private TextView mTimeTextView;
        private TextView mYearTextView;
        private TextView mNumberTextView;
        private TextView mAmountTextView;
        private TextView mAccountTextView;
        private TextView mReceiverTextView;
        private TextView mCategoryTextView;
        private TextView mProjectTextView;
        private TextView mMemoTextView;
        private ImageView mTypeIcon;
        private ImageView mLocationIcon;
        private ImageView mImagesIcon;
        private ImageView mConfirmIcon;
        private SimpleDateFormat mDateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
        private SimpleDateFormat mTimeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        private boolean mShowTime;

        TransactionHolder(LayoutInflater inflater, ViewGroup parent, boolean showTime,
                          @Nullable OnIdClickListener clickListener,
                          @Nullable OnIdClickListener longClickListener) {
            super(inflater.inflate(R.layout.list_item_transaction, parent, false));

            if (clickListener != null) {
                itemView.setOnClickListener(v -> clickListener.onClick(transaction.getId()));
            }
            if (longClickListener != null) {
                itemView.setOnLongClickListener(v -> {
                    longClickListener.onClick(transaction.getId());
                    return false;
                });
            }

            //mIconTextView = itemView.findViewById(R.id.transaction_icon);
            selectionImageView = itemView.findViewById(R.id.selection_icon);
            mDateTextView = itemView.findViewById(R.id.transaction_date);
            mTimeTextView = itemView.findViewById(R.id.transaction_time);
            mYearTextView = itemView.findViewById(R.id.transaction_date_year);
            mNumberTextView = itemView.findViewById(R.id.transaction_number);
            mAmountTextView = itemView.findViewById(R.id.transaction_amount);
            mAccountTextView = itemView.findViewById(R.id.transaction_account_name_or_balance);
            mReceiverTextView = itemView.findViewById(R.id.transaction_receiver);
            mCategoryTextView = itemView.findViewById(R.id.transaction_category);
            mProjectTextView = itemView.findViewById(R.id.transaction_project);
            mMemoTextView = itemView.findViewById(R.id.transaction_memo);
            mTypeIcon = itemView.findViewById(R.id.transaction_icon_type);
            mLocationIcon = itemView.findViewById(R.id.transaction_icon_location);
            mImagesIcon = itemView.findViewById(R.id.transaction_icon_images);
            mConfirmIcon = itemView.findViewById(R.id.transaction_icon_confirm);
            mShowTime = showTime;
            mTimeTextView.setVisibility(mShowTime ? View.VISIBLE : View.GONE);
        }

        public void bind(Transaction transaction,
                         BigDecimal balance,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> receivers,
                         Dictionary<Integer, String> categories,
                         Dictionary<Integer, String> projects,
                         boolean hasSplits,
                         boolean hasLocation,
                         boolean hasImages,
                         boolean isActive) {

            this.transaction = transaction;
            mTypeIcon.setImageResource(
                    transaction.getAmount().compareTo(BigDecimal.ZERO) > 0 ?
                            R.drawable.ic_arrow_income_24dp :
                            R.drawable.ic_arrow_expense_24dp);
            mLocationIcon.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
            mImagesIcon.setVisibility(hasImages ? View.VISIBLE : View.GONE);
            mConfirmIcon.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
            int year = DateTimeHelper.getYear(transaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(String.format(Locale.getDefault(), "%d", year));//Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            mDateTextView.setText(mDateFormat.format(transaction.getDate()));
            if (mShowTime) {
                mTimeTextView.setText(mTimeFormat.format(transaction.getDate()));
            }
            if (transaction.getNumber() != null && transaction.getNumber().trim().length() > 0) {
                mNumberTextView.setVisibility(View.VISIBLE);
                mNumberTextView.setText(transaction.getNumber().trim());
            } else {
                mNumberTextView.setVisibility(View.GONE);
            }
            mAmountTextView.setText(currencies.get(transaction.getAccountId()).amountToText(transaction.getAmount()));
            if (getContext() != null) {
                if (transaction.getAmount().compareTo(BigDecimal.ZERO) < 0) {
                    mAmountTextView.setTextColor(getColor(getContext(), R.color.amountNegative));
                } else {
                    mAmountTextView.setTextColor(getColor(getContext(), R.color.amountPositive));
                }
            }
            if (balance != null) {
                mAccountTextView.setText(currencies.get(transaction.getAccountId()).amountToText(balance));
                mAccountTextView.setVisibility(View.VISIBLE);
            } else {
                mAccountTextView.setVisibility(View.GONE);
            }
            if (transaction.getReceiverId() != null) {
                mReceiverTextView.setText(receivers.get(transaction.getReceiverId()));
                mReceiverTextView.setVisibility(View.VISIBLE);
            } else {
                mReceiverTextView.setVisibility(View.GONE);
            }
            if (transaction.getCategoryId() != null) {
                mCategoryTextView.setText(categories.get(transaction.getCategoryId()));
                mCategoryTextView.setVisibility(View.VISIBLE);
            } else {
                if (hasSplits) {
                    mCategoryTextView.setText(getString(R.string.has_splits_text));
                    mCategoryTextView.setVisibility(View.VISIBLE);
                } else {
                    mCategoryTextView.setVisibility(View.GONE);
                }
            }
            if (transaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(transaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = transaction.getMemo() != null ? transaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                memo = MemoTemplatesHelper.processTemplates(getContext(), memo,
                        transaction.getDate());
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
            itemView.setActivated(isActive);
            selectionImageView.setVisibility(isActive ? View.VISIBLE : View.GONE);
        }
    }

    private class TransferHolder extends RecyclerView.ViewHolder {
        private Transaction transaction;
        private ImageView selectionImageView;
        private TextView mDateTextView;
        private TextView mTimeTextView;
        private TextView mYearTextView;
        private TextView mNumberTextView;
        private TextView mAmountTextView;
        private TextView mAccountTextView;
        private TextView mDestTextView;
        private TextView mSourceTextView;
        private TextView mProjectTextView;
        private TextView mMemoTextView;
        private ImageView mLocationIcon;
        private ImageView mImagesIcon;
        private ImageView mConfirmIcon;
        private SimpleDateFormat mDateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
        private SimpleDateFormat mTimeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        private boolean mShowTime;

        TransferHolder(LayoutInflater inflater, ViewGroup parent, boolean showTime,
                       @Nullable OnIdClickListener clickListener,
                       @Nullable OnIdClickListener longClickListener) {
            super(inflater.inflate(R.layout.list_item_transaction_transfer, parent, false));

            if (clickListener != null) {
                itemView.setOnClickListener(v -> clickListener.onClick(transaction.getId()));
            }
            if (longClickListener != null) {
                itemView.setOnLongClickListener(v -> {
                    longClickListener.onClick(transaction.getId());
                    return true;
                });
            }

            //mIconTextView = itemView.findViewById(R.id.transaction_icon);
            selectionImageView = itemView.findViewById(R.id.selection_icon);
            mDateTextView = itemView.findViewById(R.id.transfer_date);
            mTimeTextView = itemView.findViewById(R.id.transfer_time);
            mYearTextView = itemView.findViewById(R.id.transfer_date_year);
            mNumberTextView = itemView.findViewById(R.id.transfer_number);
            mAmountTextView = itemView.findViewById(R.id.transfer_amount);
            mAccountTextView = itemView.findViewById(R.id.transfer_account_name_or_balance);
            mDestTextView = itemView.findViewById(R.id.transfer_dest);
            mSourceTextView = itemView.findViewById(R.id.transfer_source);
            mProjectTextView = itemView.findViewById(R.id.transfer_project);
            mMemoTextView = itemView.findViewById(R.id.transfer_memo);
            mLocationIcon = itemView.findViewById(R.id.transfer_icon_location);
            mImagesIcon = itemView.findViewById(R.id.transfer_icon_images);
            mConfirmIcon = itemView.findViewById(R.id.transfer_icon_confirm);
            mShowTime = showTime;
            mTimeTextView.setVisibility(mShowTime ? View.VISIBLE : View.GONE);
        }

        public void bind(Transaction transaction,
                         Transaction otherTransaction,
                         BigDecimal balance,
                         MoneyWalletDatabase db,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> projects,
                         boolean hasLocation,
                         boolean hasImages,
                         boolean isActive) {

            this.transaction = transaction;
            mLocationIcon.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
            mImagesIcon.setVisibility(hasImages ? View.VISIBLE : View.GONE);
            mConfirmIcon.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
            int year = DateTimeHelper.getYear(transaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(String.format(Locale.getDefault(), "%d", year));//Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            mDateTextView.setText(mDateFormat.format(transaction.getDate()));
            if (mShowTime) {
                mTimeTextView.setText(mTimeFormat.format(transaction.getDate()));
            }
            if (transaction.getNumber() != null && transaction.getNumber().trim().length() > 0) {
                mNumberTextView.setVisibility(View.VISIBLE);
                mNumberTextView.setText(transaction.getNumber().trim());
            } else {
                mNumberTextView.setVisibility(View.GONE);
            }
            mAmountTextView.setText(currencies.get(transaction.getAccountId()).amountToText(transaction.getAmount()));
            if (balance != null) {
                mAccountTextView.setText(currencies.get(transaction.getAccountId()).amountToText(balance));
                mAccountTextView.setVisibility(View.VISIBLE);
            } else {
                mAccountTextView.setVisibility(View.GONE);
            }
            if (mAccount.getType() == AccountType.Loan) {
                if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                    mSourceTextView.setText(
                            getString(R.string.transfer_from_debt_to_account_positive)
                    );
                } else {
                    mSourceTextView.setText(
                            getString(R.string.transfer_from_debt_to_account_negative)
                    );
                }
                if (otherTransaction != null) {
                    mDestTextView.setText(
                            String.format(
                                    "[%s]",
                                    accounts.get(otherTransaction.getAccountId())
                            )
                    );
                }
            } else if (otherTransaction != null) {
                if (db.getTransactionDao().getTransactionAccountType(otherTransaction.getAccountId())
                        == AccountType.Loan) {
                    if (transaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                        mSourceTextView.setText(
                                getString(R.string.transfer_from_account_to_debt_positive)
                        );
                    } else {
                        mSourceTextView.setText(
                                getString(R.string.transfer_from_account_to_debt_negative)
                        );
                    }
                    mDestTextView.setText(
                            String.format(
                                    "[%s]",
                                    accounts.get(otherTransaction.getAccountId())
                            )
                    );
                } else {
                    mDestTextView.setText(
                            String.format(
                                    getString(R.string.transfer_dest),
                                    accounts.get(transaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? otherTransaction.getAccountId() : transaction.getAccountId())
                            )
                    );
                    mSourceTextView.setText(
                            String.format(
                                    getString(R.string.transfer_source),
                                    accounts.get(transaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? transaction.getAccountId() : otherTransaction.getAccountId())
                            )
                    );
                }
            }
            if (transaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(transaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = transaction.getMemo() != null ? transaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                if (getContext() != null) {
                    memo = MemoTemplatesHelper.processTemplates(getContext(), memo,
                            transaction.getDate());
                }
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
            itemView.setActivated(isActive);
            selectionImageView.setVisibility(isActive ? View.VISIBLE : View.GONE);
        }
    }

    private class TransactionAdapter extends PagedListAdapter<Transaction, RecyclerView.ViewHolder> {
        final LiveData<PagedList<Transaction>> transactionsList;
        private TransactionDao mTransactionsDao;
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
        private Dictionary<Integer, String> mAccounts = new Hashtable<>();
        private Dictionary<Integer, String> mReceivers = new Hashtable<>();
        private Dictionary<Integer, String> mCategories = new Hashtable<>();
        private Dictionary<Integer, String> mProjects = new Hashtable<>();
        private List<BalanceItem> mBalanceList = new ArrayList<>();
        private boolean mNewList = true;
        private boolean showTime;
        private SelectionTracker<Long> tracker;
        private OnIdClickListener clickListener;
        private OnIdClickListener longClickListener;
        private MoneyWalletDatabase database;
        private boolean waitingForData = false;
        private int firstItemsToUpdate;

        TransactionAdapter(Activity activity, MoneyWalletDatabase database, String searchText,
                           TransactionFilterModeEnum filter, OnIdClickListener clickListener,
                           OnIdClickListener longClickListener) {
            super(new DiffUtil.ItemCallback<Transaction>() {
                @Override
                public boolean areItemsTheSame(@NonNull Transaction oldUser, @NonNull Transaction newUser) {
                    // User properties may have changed if reloaded from the DB, but ID is fixed
                    return oldUser.getId() == newUser.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull Transaction oldUser, @NonNull Transaction newUser) {
                    // NOTE: if you use equals, your object must properly override Object#equals()
                    // Incorrectly returning false here will result in too many animations.
                    return oldUser.equals(newUser);
                }
            });

            this.database = database;
            mTransactionsDao = database.getTransactionDao();
            PagedList.Config pagedListConfig =
                    (new PagedList.Config.Builder())
                            .setEnablePlaceholders(true)
                            .setPrefetchDistance(50)
                            .setPageSize(50)
                            .setInitialLoadSizeHint(20)
                            .build();
            transactionsList = (new LivePagedListBuilder<>(mTransactionsDao.getForAccount(mAccount.getId(), searchText, filter), pagedListConfig))
                    .setBoundaryCallback(new PagedList.BoundaryCallback<Transaction>() {
                        @Override
                        public void onZeroItemsLoaded() {
                            mBalanceList.clear();
                            super.onZeroItemsLoaded();
                        }

                        @Override
                        public void onItemAtFrontLoaded(@NonNull Transaction itemAtFront) {
//                            if (mBalanceList.size() > 0) {
//                                BalanceItem item = mBalanceList.get(0);
//                                if (item.Id != itemAtFront.getId()) {
//                                    BigDecimal amount = item.Balance.add(itemAtFront.getAmount());
//                                    mBalanceList.add(0, new BalanceItem(itemAtFront.getId(), amount));
//                                }
//                            }
                            for (int i = 0; i < mBalanceList.size(); ++i) {
                                if (mBalanceList.get(i).Id == itemAtFront.getId()) {
                                    //Edited existing item
                                    BigDecimal balance = mAccount.getBalance();
                                    int position = Math.min(i + 1, mBalanceList.size() - 1);
                                    for (int j = 0; j <= position; ++j) {
                                        mBalanceList.get(j).Balance = balance;
                                        balance = balance.subtract(mBalanceList.get(j).Amount);
                                    }
                                    new Handler().postDelayed(
                                            () -> notifyItemRangeChanged(0, position + 1),
                                            100);
                                    break;
                                }
                            }
                            super.onItemAtFrontLoaded(itemAtFront);
                        }

                        @Override
                        public void onItemAtEndLoaded(@NonNull Transaction itemAtEnd) {
//                            if (mBalanceList.size() > 0) {
//                                mBalanceList.add(itemAtEnd.getAmount());
//                                for (int i = mBalanceList.size() - 2; i >= 0; --i) {
//                                    BigDecimal amount = mBalanceList.get(i + 1);
//                                    amount = amount.subtract(itemAtEnd.getAmount());
//                                    mBalanceList.set(i, amount);
//                                }
//                            }
                            super.onItemAtEndLoaded(itemAtEnd);
                        }
                    })
                    .build();
            this.showTime = PreferenceManager.getDefaultSharedPreferences(activity).getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false);
            this.clickListener = clickListener;
            this.longClickListener = longClickListener;
            setHasStableIds(true);
        }

        void setTracker(SelectionTracker<Long> tracker) {
            this.tracker = tracker;
        }

        void setPagedList(PagedList<Transaction> pagedList) {
            boolean refresh = waitingForData && firstItemsToUpdate >= 0;
            waitingForData = false;
            this.submitList(pagedList, () -> {
                if (refresh) {
                    notifyItemRangeChanged(0, firstItemsToUpdate);
                }
            });
        }

        void waitForList(int firstItemsToUpdate) {
            waitingForData = true;
            this.firstItemsToUpdate = firstItemsToUpdate;
        }

        private class BalanceItem {
            int Id;
            BigDecimal Balance;
            BigDecimal Amount;

            BalanceItem() {
                this(0, BigDecimal.ZERO, BigDecimal.ZERO);
            }

            BalanceItem(int id, double balance, BigDecimal amount) {
                this(id, BigDecimal.valueOf(balance), amount);
            }

            BalanceItem(int id, BigDecimal balance, BigDecimal amount) {
                this.Id = id;
                this.Balance = balance;
                this.Amount = amount;
            }
        }

        private BigDecimal getBalance(MoneyWalletDatabase db, int position, int id) {
            if (hasSearch || hasFilter || waitingForData) {
                mNewList = false;
                return null;
            }
            if (position == 0) {
                Transaction transaction = getItem(position);
                if (transaction != null) {
                    double balance = db.getAccountDao().getBalance(mAccount.getId());
                    if (mBalanceList.size() > 0) {
                        BalanceItem balanceItem = mBalanceList.get(0);
                        if (balanceItem.Id != transaction.getId()) {
                            mBalanceList.add(0, new BalanceItem(transaction.getId(), balance, transaction.getAmount()));
                        } else if (balanceItem.Amount.compareTo(transaction.getAmount()) != 0) {
                            //Updating balances
                            updateAmount(position, transaction.getAmount());
                        }
                    } else {
                        mBalanceList.add(0, new BalanceItem(transaction.getId(), balance, transaction.getAmount()));
                    }
                } else {
                    mBalanceList.add(0, new BalanceItem());
                }
            } else if (position == (getItemCount() - 1)) {
                insertToBottom(position);
            } else {
                //In the middle
                if (position < (getItemCount() - 1)) {
                    if (position == mBalanceList.size() && mNewList) {
                        insertToBottom(position);
                    } else {
                        if (position >= mBalanceList.size()) {
                            if (mBalanceList.isEmpty()) {
                                //Inserting first item with current account balance
                                Transaction t = getItem(0);
                                if (t == null) {
                                    return BigDecimal.ZERO;
                                }
                                double balance = db.getAccountDao().getBalance(mAccount.getId());
                                mBalanceList.add(0, new BalanceItem(t.getId(), balance, t.getAmount()));
                            }
                            for (int i = mBalanceList.size() - 1; i < position; ++i) {
                                Transaction t = getItem(i + 1);
                                if (t == null) {
                                    return BigDecimal.ZERO;
                                }
                                BalanceItem b = mBalanceList.get(i);
                                mBalanceList.add(new BalanceItem(t.getId(), b.Balance.subtract(b.Amount), t.getAmount()));
                            }
                        } else {
                            Transaction transaction = getItem(position);
                            BalanceItem balanceItem = mBalanceList.get(position);
                            if (transaction != null) {
                                if (transaction.getId() != balanceItem.Id) {
                                    for (int i = 0; i < mBalanceList.size(); ++i) {
                                        BalanceItem bi = mBalanceList.get(i);
                                        if (bi.Id == id) {
                                            if (i != position) {
                                                //Exchanging items
                                                mBalanceList.remove(i);
                                                mBalanceList.add(position, bi);
                                                //Updating balance between items
                                                int max = Math.min(Math.max(i, position) + 1, mBalanceList.size() - 1);
                                                int min = Math.min(i, position);
                                                BigDecimal balance = min > 0
                                                        ? mBalanceList.get(min - 1).Balance.subtract(mBalanceList.get(min - 1).Amount)
                                                        : mAccount.getBalance();
                                                for (int j = min; j <= max; ++j) {
                                                    mBalanceList.get(j).Balance = balance;
                                                    balance = balance.subtract(mBalanceList.get(j).Amount);
                                                }
                                                new Handler().postDelayed(
                                                        () -> notifyItemRangeChanged(min, max - min),
                                                        100);
                                            }
                                            return bi.Balance;
                                        }
                                    }
                                    //Adding new item with the value of the next item (values update following)
                                    mBalanceList.add(
                                            position,
                                            new BalanceItem(
                                                    transaction.getId(),
                                                    balanceItem.Balance,
                                                    transaction.getAmount()));
                                    //Updating balance for the rest of items, including just added one
                                    for (int i = position; i >= 0; --i) {
                                        balanceItem = mBalanceList.get(i);
                                        balanceItem.Balance = balanceItem.Balance
                                                .add(transaction.getAmount());
                                    }
                                    new Handler().postDelayed(
                                            () -> notifyItemRangeChanged(0, position + 1),
                                            100);
                                } else if (balanceItem.Amount.compareTo(transaction.getAmount()) != 0) {
                                    //Updating balances
                                    updateAmount(position, transaction.getAmount());
                                }
                            }
                        }
                    }
                }
            }
            if (mBalanceList.size() == getItemCount()) {
                mNewList = false;
            }
            return position < mBalanceList.size()
                    ? mBalanceList.get(position).Balance
                    : BigDecimal.ZERO;
        }

        private void insertToBottom(int position) {
            if (position >= mBalanceList.size()) {
                Transaction transaction = getItem(position);
                BalanceItem balanceItemPrev = mBalanceList.get(position - 1);
                if (transaction != null &&
                        transaction.getId() != balanceItemPrev.Id &&
                        position <= mBalanceList.size()) {
                    if (mNewList) {
                        mBalanceList.add(
                                new BalanceItem(
                                        transaction.getId(),
                                        balanceItemPrev.Balance.subtract(balanceItemPrev.Amount),
                                        transaction.getAmount()));
                    } else {
                        //Inserting new item to the bottom and updating all previous balance
                        mBalanceList.add(
                                new BalanceItem(
                                        transaction.getId(),
                                        transaction.getAmount(),
                                        transaction.getAmount()));
                        for (int i = position - 1; i >= 0; --i) {
                            BalanceItem balanceItem = mBalanceList.get(i);
                            balanceItem.Balance = balanceItem.Balance
                                    .add(transaction.getAmount());
                        }
                        new Handler().postDelayed(
                                () -> notifyItemRangeChanged(0, position + 1),
                                100);
                    }
                } else {
                    mBalanceList.add(new BalanceItem());
                }
            } else {
                Transaction transaction = getItem(position);
                if (transaction != null) {
                    BalanceItem balanceItem = mBalanceList.get(position);
                    if (balanceItem.Id == transaction.getId() &&
                            balanceItem.Amount.compareTo(transaction.getAmount()) != 0) {
                        updateAmount(position, transaction.getAmount());
                    }
                }
            }
        }

        int itemDeleted(Transaction transaction) {
            for (int i = 0; i < mBalanceList.size(); ++i) {
                BalanceItem item = mBalanceList.get(i);
                if (item.Id == transaction.getId()) {
                    mBalanceList.remove(i);
                    for (int j = i - 1; j >= 0; --j) {
                        item = mBalanceList.get(j);
                        item.Balance = item.Balance.subtract(transaction.getAmount());
                    }
                    return i;
                }
            }
            return -1;
        }

        private void updateAmount(int position, BigDecimal newAmount) {
            //After editing amount updating balance of all transaction above the current
            BalanceItem balanceItem = mBalanceList.get(position);
            BigDecimal difference = newAmount.subtract(balanceItem.Amount);
            balanceItem.Amount = newAmount;
            for (int i = position; i >= 0; --i) {
                balanceItem = mBalanceList.get(i);
                balanceItem.Balance = balanceItem.Balance
                        .add(difference);
            }
            if (position > 0) {
                new Handler().postDelayed(
                        () -> notifyItemRangeChanged(0, position),
                        100);
            }
        }

        private void processCurrencyForAccount(int accountId, MoneyWalletDatabase db) {
            Currency currency = mCurrencies.get(accountId);
            if (currency == null) {
                currency = db.getCurrencyDao().getForAccount(accountId);
                mCurrencies.put(accountId, currency);
            }
        }

        private void processAccount(int accountId, MoneyWalletDatabase db) {
            String accountName = mAccounts.get(accountId);
            if (accountName == null) {
                Account account = db.getAccountDao().get(accountId);
                accountName = account != null ? account.getName() : "[Deleted " + accountId + "]";
                mAccounts.put(accountId, accountName);
            }
        }

        private void processReceiver(int receiverId, MoneyWalletDatabase db) {
            String receiver = mReceivers.get(receiverId);
            if (receiver == null) {
                receiver = db.getReceiverDao().get(receiverId).getName();
                mReceivers.put(receiverId, receiver);
            }
        }

        private void processCategory(int categoryId, MoneyWalletDatabase db) {
            String category = mCategories.get(categoryId);
            if (category == null) {
                category = db.getCategoryDao().get(categoryId).getFullName();
                if (category != null) {
                    mCategories.put(categoryId, category);
                }
            }
        }

        private void processProject(int projectId, MoneyWalletDatabase db) {
            String project = mProjects.get(projectId);
            if (project == null) {
                project = db.getProjectDao().get(projectId).getFullName();
                if (project != null) {
                    mProjects.put(projectId, project);
                }
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, final int position) {
            Transaction transaction = getItem(position);
            if (transaction == null || getContext() == null)
                return;

            Transaction otherTransaction = null;
            boolean hasSplits = false;
            boolean hasLocation = mTransactionsDao.hasLocation(transaction.getId());
            boolean hasImages = mTransactionsDao.hasImages(transaction.getId());
            processCurrencyForAccount(transaction.getAccountId(), database);
            processAccount(transaction.getAccountId(), database);
            if (transaction.getOtherTransactionId() != null) {
                otherTransaction = mTransactionsDao.get(transaction.getOtherTransactionId());
                if (otherTransaction != null) {
                    processCurrencyForAccount(otherTransaction.getAccountId(), database);
                    processAccount(otherTransaction.getAccountId(), database);
                    if (otherTransaction.getProjectId() != null) {
                        processProject(otherTransaction.getProjectId(), database);
                    }
                }
            } else {
                if (transaction.getReceiverId() != null) {
                    processReceiver(transaction.getReceiverId(), database);
                }
                if (transaction.getCategoryId() != null) {
                    processCategory(transaction.getCategoryId(), database);
                } else {
                    hasSplits = mTransactionsDao.hasSplits(transaction.getId());
                }
            }
            if (transaction.getProjectId() != null) {
                processProject(transaction.getProjectId(), database);
            }
            if (holder instanceof TransactionHolder) {
                ((TransactionHolder) holder).bind(transaction, getBalance(database, position, transaction.getId()), mCurrencies,
                        mReceivers, mCategories, mProjects, hasSplits, hasLocation, hasImages, tracker != null && tracker.isSelected((long) transaction.getId()));
            } else {
                ((TransferHolder) holder).bind(transaction, otherTransaction, getBalance(database, position, transaction.getId()),
                        database, mCurrencies, mAccounts, mProjects, hasLocation, hasImages, tracker != null && tracker.isSelected((long) transaction.getId()));
            }
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            RecyclerView.ViewHolder viewHolder;
            if (viewType == 1) {
                viewHolder = new TransferHolder(layoutInflater, parent, showTime, clickListener, longClickListener);
            } else {
                viewHolder = new TransactionHolder(layoutInflater, parent, showTime, clickListener, longClickListener);
            }
            return viewHolder;
        }

        @Override
        public int getItemViewType(int position) {
            Transaction transaction = getItem(position);
            if (transaction != null && transaction.getOtherTransactionId() != null) {
                return 1;
            }
            return 0;
        }

        @Override
        public long getItemId(int position) {
            if (position >= this.getItemCount())
                return -1;
            Transaction transaction = getItem(position);
            return transaction != null ? transaction.getId() : -1;
        }
    }
}
