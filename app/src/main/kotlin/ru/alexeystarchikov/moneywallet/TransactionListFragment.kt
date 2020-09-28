package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.app.AlertDialog;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.preference.PreferenceManager;
import androidx.recyclerview.selection.ItemDetailsLookup;
import androidx.recyclerview.selection.SelectionTracker;
import androidx.recyclerview.selection.StorageStrategy;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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
import ru.alexeystarchikov.moneywallet.Dialogs.CategorySelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverSelectionDialogFragment;
import ru.alexeystarchikov.moneywallet.eventbus.EventBus;
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue;
import ru.alexeystarchikov.moneywallet.models.Account;
import ru.alexeystarchikov.moneywallet.models.Category;
import ru.alexeystarchikov.moneywallet.models.Currency;
import ru.alexeystarchikov.moneywallet.models.Project;
import ru.alexeystarchikov.moneywallet.models.Receiver;
import ru.alexeystarchikov.moneywallet.models.ReviewType;
import ru.alexeystarchikov.moneywallet.models.Split;
import ru.alexeystarchikov.moneywallet.models.Transaction;
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum;
import ru.alexeystarchikov.moneywallet.RecyclerView.TransactionAdapter;
import ru.alexeystarchikov.moneywallet.Reports.Dialogs.MyStableIdKeyProvider;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionsListViewModel;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class TransactionListFragment extends Fragment implements OnBackPressed {

    private static final String ARG_REVIEW_TYPE = TransactionListFragment.class.getName() + ".REVIEW_TYPE";

    public static TransactionListFragment newInstance(ReviewType reviewType) {
        TransactionListFragment fragment = new TransactionListFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_REVIEW_TYPE, reviewType.ordinal());
        fragment.setArguments(args);
        return fragment;
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    @Inject
    EventBus eventBus;
    @BindView(R.id.transactions_add_transaction)
    FloatingActionButton fab;
    private TransactionsListViewModel mViewModel;
    @BindView(R.id.transaction_recycler_view)
    RecyclerView mTransactionRecyclerView;
    @BindView(R.id.no_transactions)
    TextView noTransactionTextView;

    private Unbinder unbinder;
    private Snackbar snackbar;

    private ReviewType mReviewType;
    private TransactionAdapter adapter;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private Menu optionsMenu;
    private SelectionTracker<Long> tracker;
    private boolean selectionMode = false;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = new ViewModelProvider(getActivity(), mViewModelFactory).get(TransactionsListViewModel.class);
        }

        if (getArguments() != null) {
            mReviewType = ReviewType.values()[getArguments().getInt(ARG_REVIEW_TYPE)];
        } else {
            mReviewType = ReviewType.MonthExpense;
        }

        if (getActivity() != null) {
            ActionBar actionBar = ((SingleFragmentActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(getTitle());
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        mLastFilterState = "";
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction_list, container, false);

        unbinder = ButterKnife.bind(this, view);

        mTransactionRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        mTransactionRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE && fab != null)
                    fab.show();
                super.onScrollStateChanged(recyclerView, newState);
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 || dy < 0 && fab != null && fab.isShown())
                    fab.hide();
            }
        });

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mViewModel.filter().observe(getViewLifecycleOwner(), filter -> {
            String query = "";
            if (optionsMenu != null) {
                MenuItem item = optionsMenu.findItem(R.id.list_transaction_menu_search);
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
        switch (item.getItemId()) {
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
                                for (long id : tracker.getSelection()) {
                                    Transaction transaction = mDatabase.getTransactionDao().get((int) id);
                                    if (transaction != null) { //Could be null since deleting transfers delete both transactions
                                        deleteTransaction(transaction);
                                    }
                                }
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
                                if (adapter.getCurrentList() != null) {
                                    TransactionDao transactionDao = mDatabase.getTransactionDao();
                                    for (long id : tracker.getSelection()) {
                                        Transaction transaction = transactionDao.get((int) id);
                                        if (transaction != null) {
                                            confirmTransaction(transaction);
                                        }
                                    }
                                }
                                tracker.clearSelection();
                            })
                            .show();
                }
                return true;
            case R.id.duplicate_transaction:
                Intent transactionIntent = TransactionActivity.Companion.newIntent(getContext(), tracker.getSelection().iterator().next().intValue(), true);
                startActivity(transactionIntent);
                tracker.clearSelection();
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
                    CategorySelectionDialogFragment fragment = CategorySelectionDialogFragment.Companion.newInstance(0);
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
        return super.onOptionsItemSelected(item);
    }

    @OnClick(R.id.transactions_add_transaction)
    void addTransactionClick() {
        Intent transactionIntent = TransactionActivity.Companion.newIntent(getContext());
        startActivity(transactionIntent);
    }

    private String mLastFilterState;

    private void updateUI(String searchText, TransactionFilterModeEnum filter) {
        String filterState = filter.toString() + "_" + searchText;
        if (!StringUtils.textChanged(mLastFilterState, filterState)) {
            return;
        }
        mLastFilterState = filterState;
        //Getting list of transactions and initializing RecyclerView
        if (adapter != null && adapter.mTransactionsList != null) {
            adapter.mTransactionsList.removeObservers(getViewLifecycleOwner());
        }
        adapter = new TransactionAdapter(
                getActivity(),
                mDatabase,
                mDatabase.getTransactionDao().getReviewTransactions(mReviewType, searchText, filter),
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
        adapter.mTransactionsList.observe(getViewLifecycleOwner(), pagedList -> {
            selectionMode = false;
            updateSelectionMode();
            adapter.submitList(pagedList);
            noTransactionTextView.setVisibility(pagedList.isEmpty()
                    ? View.VISIBLE
                    : View.GONE
            );
        });
        mTransactionRecyclerView.setAdapter(adapter);

        tracker = new SelectionTracker.Builder<>(
                "mySelection",
                mTransactionRecyclerView,
                new MyStableIdKeyProvider(mTransactionRecyclerView),
                new ItemDetailsLookup<Long>() {
                    @Nullable
                    @Override
                    public ItemDetails<Long> getItemDetails(@NonNull MotionEvent e) {
                        View view = mTransactionRecyclerView.findChildViewUnder(e.getX(), e.getY());
                        if (view != null) {
                            RecyclerView.ViewHolder vh = mTransactionRecyclerView.getChildViewHolder(view);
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
            Currency currency = mDatabase.getCurrencyDao().getMainCurrency();
            mDatabase.getTransactionDao().getReviewSum(mReviewType, searchText, filter).observe(getViewLifecycleOwner(), amount -> {
                String text = getString(R.string.transactions_filter_total_sum, currency.amountToText(amount));
                if (snackbar == null) {
                    snackbar = Snackbar.make(getView(), text, Snackbar.LENGTH_INDEFINITE)
                            .setAction(R.string.transactions_filter_hide_total_sum, v -> {
                                mViewModel.setFilter(TransactionFilterModeEnum.None);
                                MenuItem menuItem = optionsMenu.findItem(R.id.list_transaction_menu_search);
                                menuItem.collapseActionView();
                            })
                            .addCallback(new Snackbar.Callback() {
                                private int paddingBottom = 0;

                                @Override
                                public void onShown(Snackbar sb) {
                                    if (mTransactionRecyclerView != null) {
                                        paddingBottom = mTransactionRecyclerView.getPaddingBottom();
                                        int offset = sb != null
                                                ? sb.getView().getHeight()
                                                : 0;
                                        mTransactionRecyclerView.setPadding(
                                                mTransactionRecyclerView.getPaddingLeft(),
                                                mTransactionRecyclerView.getPaddingTop(),
                                                mTransactionRecyclerView.getPaddingRight(),
                                                offset
                                        );
                                    }
                                }

                                @Override
                                public void onDismissed(Snackbar transientBottomBar, int event) {
                                    if (mTransactionRecyclerView != null) {
                                        mTransactionRecyclerView.setPadding(
                                                mTransactionRecyclerView.getPaddingLeft(),
                                                mTransactionRecyclerView.getPaddingTop(),
                                                mTransactionRecyclerView.getPaddingRight(),
                                                paddingBottom
                                        );
                                    }
                                }
                            });
                } else {
                    snackbar.setText(text);
                }
                snackbar.show();
            });
        } else if (snackbar != null) {
            snackbar.dismiss();
        }
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_list_transaction, menu);
        optionsMenu = menu;

        MenuItem menuItem = menu.findItem(R.id.list_transaction_menu_search);
//        menuItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
//            @Override
//            public boolean onMenuItemActionExpand(MenuItem menuItem) {
//                return true;
//            }
//
//            @Override
//            public boolean onMenuItemActionCollapse(MenuItem menuItem) {
//                updateUI("");
//                return true;
//            }
//        });
        SearchView searchView = (SearchView) menuItem.getActionView();
        compositeDisposable.add(RxSearchView.queryTextChangeEvents(searchView)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(text -> {
                    TransactionFilterModeEnum filterMode = mViewModel.filter().getValue();
                    updateUI(text, filterMode != null ? filterMode : TransactionFilterModeEnum.None);
                }));
        menu.findItem(R.id.menu_filter_incomes).setVisible(mReviewType == ReviewType.Total);
        menu.findItem(R.id.menu_filter_expenses).setVisible(mReviewType == ReviewType.Total);

        mViewModel.filter().observe(getViewLifecycleOwner(), filter -> {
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

    @Override
    public boolean onBackPressed() {
        if (selectionMode) {
            selectionMode = false;
            tracker.clearSelection();
            return false;
        }
        return true;
    }

    private String getTitle() {
        String title = null;
        if (mReviewType == ReviewType.DayIncome) {
            title = getString(R.string.review_title_day_incomes);
        } else if (mReviewType == ReviewType.DayExpense) {
            title = getString(R.string.review_title_day_expenses);
        } else if (mReviewType == ReviewType.WeekIncome) {
            title = getString(R.string.review_title_week_incomes);
        } else if (mReviewType == ReviewType.WeekExpense) {
            title = getString(R.string.review_title_week_expenses);
        } else if (mReviewType == ReviewType.MonthIncome) {
            title = getString(R.string.review_title_month_incomes);
        } else if (mReviewType == ReviewType.MonthExpense) {
            title = getString(R.string.review_title_month_expenses);
        } else if (mReviewType == ReviewType.Total) {
            title = getString(R.string.review_title_all_transactions);
        }
        return title;
    }

    private void editTransaction(int id) {
        Intent transactionIntent = TransactionActivity.Companion.newIntent(getContext(), id);
        startActivity(transactionIntent);
    }

    private void deleteTransaction(Transaction transaction) {
        TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
        eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(oldTransactionNotification, null));
        Account account = mDatabase.getAccountDao().get(transaction.getAccountId());
        if (account.getBalance() == null) {
            account.setBalance(mDatabase.getAccountDao().getBalance(account.getId()));
        }
        account.setBalance(account.getBalance().subtract(transaction.getAmount()));
        mDatabase.getAccountDao().update(account);
        if (transaction.getOtherTransactionId() != null) {
            Transaction otherTransaction = mDatabase.getTransactionDao().get(transaction.getOtherTransactionId());
            if (otherTransaction != null) {
                account = mDatabase.getAccountDao().get(otherTransaction.getAccountId());
                if (account.getBalance() == null)
                    account.setBalance(mDatabase.getAccountDao().getBalance(account.getId()));
                account.setBalance(account.getBalance().subtract(otherTransaction.getAmount()));
                mDatabase.getAccountDao().update(account);
            }
        }
        mDatabase.getTransactionDao().removeTransaction(transaction);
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

            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
            eventBus.publish(EventQueue.INSTANCE.getTRANSACTION_NOTIFICATION_EVENT(), new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
        }
    }

    private void updateSelectionMode() {
        if (getActivity() != null) {
            ActionBar actionBar = ((SingleFragmentActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                actionBar.setTitle(selectionMode
                        ? Integer.toString(tracker.getSelection().size())
                        : getTitle());
                if (selectionMode) {
                    Currency currency = mDatabase.getCurrencyDao().getMainCurrency();
                    boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getActivity()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                    currency.setPreserveDecimals(preserveDecimals);
                    BigDecimal selectedAmount = mDatabase.getTransactionDao().sumTransactions(tracker.getSelection());
                    actionBar.setSubtitle(currency.amountToText(selectedAmount));
                } else {
                    actionBar.setSubtitle(null);
                }
                actionBar.setHomeAsUpIndicator(selectionMode ? R.drawable.ic_clear_black_24dp : R.drawable.ic_arrow_back_black_24dp);
            }
        }
        if (optionsMenu != null) {
            optionsMenu.findItem(R.id.list_transaction_menu_filter).setVisible(!selectionMode);
            optionsMenu.findItem(R.id.list_transaction_menu_search).setVisible(!selectionMode);

            optionsMenu.findItem(R.id.delete_transaction).setVisible(selectionMode);
            optionsMenu.findItem(R.id.confirm_transaction).setVisible(selectionMode);
            optionsMenu.findItem(R.id.duplicate_transaction).setVisible(tracker != null && tracker.getSelection().size() == 1);
            optionsMenu.findItem(R.id.change_receiver).setVisible(selectionMode);
            optionsMenu.findItem(R.id.change_category).setVisible(selectionMode);
            optionsMenu.findItem(R.id.change_project).setVisible(selectionMode);
            optionsMenu.findItem(R.id.remove_location).setVisible(selectionMode);
        }
    }
}
