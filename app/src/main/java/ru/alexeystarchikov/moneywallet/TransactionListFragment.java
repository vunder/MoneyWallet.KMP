package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.app.AlertDialog;

import androidx.appcompat.app.ActionBar;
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

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.greenrobot.eventbus.EventBus;

import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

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
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.ReviewType;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionFilterModeEnum;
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
    @BindView(R.id.transactions_add_transaction)
    FloatingActionButton fab;
    private TransactionsListViewModel mViewModel;
    @BindView(R.id.transaction_recycler_view)
    RecyclerView mTransactionRecyclerView;
    private Unbinder unbinder;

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
                actionBar.setDisplayHomeAsUpEnabled(true);
                if (mReviewType == ReviewType.DayIncome) {
                    actionBar.setTitle(R.string.review_title_day_incomes);
                } else if (mReviewType == ReviewType.DayExpense) {
                    actionBar.setTitle(R.string.review_title_day_expenses);
                } else if (mReviewType == ReviewType.WeekIncome) {
                    actionBar.setTitle(R.string.review_title_week_incomes);
                } else if (mReviewType == ReviewType.WeekExpense) {
                    actionBar.setTitle(R.string.review_title_week_expenses);
                } else if (mReviewType == ReviewType.MonthIncome) {
                    actionBar.setTitle(R.string.review_title_month_incomes);
                } else if (mReviewType == ReviewType.MonthExpense) {
                    actionBar.setTitle(R.string.review_title_month_expenses);
                } else if (mReviewType == ReviewType.Total) {
                    actionBar.setTitle(R.string.review_title_all_transactions);
                }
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
                if (newState == RecyclerView.SCROLL_STATE_IDLE)
                    fab.show();
                super.onScrollStateChanged(recyclerView, newState);
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 || dy < 0 && fab.isShown())
                    fab.hide();
            }
        });

        return view;
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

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
    public void onDestroy() {
        compositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                if (getActivity() != null) {
                    getActivity().onBackPressed();
                }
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
            case R.id.delete_transaction:
                if (tracker.hasSelection() && getContext() != null) {
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.transaction_delete_title)
                            .setMessage(getString(R.string.transaction_delete_several_message, tracker.getSelection().size()))
                            .setNegativeButton(R.string.dialog_no, null)
                            .setPositiveButton(R.string.budget_delete, (di, w) -> {
                                for (long id : tracker.getSelection()) {
                                    deleteTransaction(mDatabase.getTransactionDao().get((int) id));
                                }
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
//            case R.id.confirm_transaction:
//                if (tracker.hasSelection() && getContext() != null) {
//                    new AlertDialog.Builder(getContext())
//                            .setTitle(R.string.transaction_confirm_title)
//                            .setMessage(getString(R.string.transaction_confirm_several_message, tracker.getSelection().size()))
//                            .setNegativeButton(R.string.dialog_no, null)
//                            .setPositiveButton(R.string.transaction_confirm, (di, w) -> {
//                                if (adapter.getCurrentList() != null) {
//                                    TransactionDao transactionDao = mDatabase.getTransactionDao();
//                                    for (long pos : tracker.getSelection()) {
//                                        Transaction transaction = adapter.getCurrentList().get((int) pos);
//                                        if (transaction != null) {
//                                            TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
//                                            transaction.setConfirmed(true);
//                                            transactionDao.update(transaction);
//                                            if (transaction.getOtherTransactionId() != null) {
//                                                Transaction otherTransaction = transactionDao.get(transaction.getOtherTransactionId());
//                                                if (otherTransaction != null) {
//                                                    otherTransaction.setConfirmed(true);
//                                                    transactionDao.update(otherTransaction);
//                                                }
//                                            }
//                                            TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
//                                            EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
//                                        }
//                                    }
//                                }
//                                tracker.clearSelection();
//                            })
//                            .show();
//                }
//                return true;
//            case R.id.duplicate_transaction:
//                Intent transactionIntent = TransactionActivity.newIntent(getContext(), tracker.getSelection().iterator().next().intValue(), true);
//                startActivity(transactionIntent);
//                tracker.clearSelection();
//                return true;
        }
        return super.onOptionsItemSelected(item);
    }

//    @Override
//    public boolean onContextItemSelected(@NonNull MenuItem item) {
//        int position;
//        try {
//            position = adapter.getPosition();
//        } catch (Exception e) {
//            e.printStackTrace();
//            return super.onContextItemSelected(item);
//        }
//        Transaction transaction = adapter.getCurrentList() != null ? adapter.getCurrentList().get(position) : null;
//        if (transaction != null) {
//            switch (item.getItemId()) {
//                case R.id.transaction_item_menu_confirm:
//                    TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
//                    transaction.setConfirmed(true);
//                    TransactionDao transactionDao = mDatabase.getTransactionDao();
//                    transactionDao.update(transaction);
//                    if (transaction.getOtherTransactionId() != null) {
//                        Transaction otherTransaction = transactionDao.get(transaction.getOtherTransactionId());
//                        if (otherTransaction != null) {
//                            otherTransaction.setConfirmed(true);
//                            transactionDao.update(otherTransaction);
//                        }
//                    }
//                    TransactionNotification newTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
//                    EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, newTransactionNotification));
//                    adapter.notifyDataSetChanged();
//                    return true;
//            }
//        }
//        return super.onContextItemSelected(item);
//    }

    @OnClick(R.id.transactions_add_transaction)
    void addTransactionClick() {
        Intent transactionIntent = TransactionActivity.newIntent(getContext());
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
        adapter.mTransactionsList.observe(getViewLifecycleOwner(), pagedList ->
        {
            adapter.submitList(pagedList);
            //TODO: Add "No transactions" text in case there is no transactions
//            view.findViewById(R.id.account_details_no_transactions).setVisibility(
//                    mDatabase.getTransactionDao()
//                            .getCountForAccount(mAccount.getId()) == 0 ?
//                            View.VISIBLE :
//                            View.GONE
//            );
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
                                        return vh.getAdapterPosition();
                                    }

                                    @Override
                                    public Long getSelectionKey() {
                                        return vh.getItemId(); //(long) adapter.getCurrentList().get(vh.getAdapterPosition()).getId();
                                    }

                                    @Override
                                    public boolean inSelectionHotspot(@NonNull MotionEvent e) {
                                        return selectionMode;
                                    }

                                    @Override
                                    public boolean inDragRegion(@NonNull MotionEvent e) {
                                        return false;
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
            }
        });
    }

    @Override
    public boolean onBackPressed() {
        if (selectionMode) {
            int[] positions = new int[tracker.getSelection().size()];
            int i = 0;
            for (long pos : tracker.getSelection()) {
                positions[i++] = (int) pos;
            }
            selectionMode = false;
            tracker.clearSelection();
            for (int pos : positions) {
                adapter.notifyItemChanged(pos);
            }

            return false;
        }
        return true;
    }

    private void editTransaction(int id) {
        Intent transactionIntent = TransactionActivity.newIntent(getContext(), id);
        startActivity(transactionIntent);
    }

    private void deleteTransaction(Transaction transaction) {
        TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
        EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, null));
        Account account = mDatabase.getAccountDao().get(transaction.getAccountId());
        account.setBalance(account.getBalance().subtract(transaction.getAmount()));
        mDatabase.getAccountDao().update(account);
        if (transaction.getOtherTransactionId() != null) {
            Transaction otherTransaction = mDatabase.getTransactionDao().get(transaction.getOtherTransactionId());
            if (otherTransaction != null) {
                account = mDatabase.getAccountDao().get(otherTransaction.getAccountId());
                account.setBalance(account.getBalance().subtract(otherTransaction.getAmount()));
                mDatabase.getAccountDao().update(account);
            }
        }
        mDatabase.getTransactionDao().removeTransaction(transaction);
    }

    private void updateSelectionMode() {
        if (getActivity() != null) {
            ActionBar actionBar = ((SingleFragmentActivity) getActivity()).getSupportActionBar();
            if (actionBar != null) {
                if (!selectionMode) {
                    if (mReviewType == ReviewType.DayIncome) {
                        actionBar.setTitle(R.string.review_title_day_incomes);
                    } else if (mReviewType == ReviewType.DayExpense) {
                        actionBar.setTitle(R.string.review_title_day_expenses);
                    } else if (mReviewType == ReviewType.WeekIncome) {
                        actionBar.setTitle(R.string.review_title_week_incomes);
                    } else if (mReviewType == ReviewType.WeekExpense) {
                        actionBar.setTitle(R.string.review_title_week_expenses);
                    } else if (mReviewType == ReviewType.MonthIncome) {
                        actionBar.setTitle(R.string.review_title_month_incomes);
                    } else if (mReviewType == ReviewType.MonthExpense) {
                        actionBar.setTitle(R.string.review_title_month_expenses);
                    } else if (mReviewType == ReviewType.Total) {
                        actionBar.setTitle(R.string.review_title_all_transactions);
                    }
                } else {
                    actionBar.setTitle(Integer.toString(tracker.getSelection().size()));
                }
                actionBar.setHomeAsUpIndicator(!selectionMode ? R.drawable.ic_arrow_back_black_24dp : R.drawable.ic_clear_black_24dp);
            }
        }
        if (optionsMenu != null) {
            optionsMenu.findItem(R.id.list_transaction_menu_filter).setVisible(!selectionMode);
            optionsMenu.findItem(R.id.list_transaction_menu_search).setVisible(!selectionMode);
//            optionsMenu.findItem(R.id.account_details_match_balance).setVisible(!selectionMode);
//            optionsMenu.findItem(R.id.account_details_menu_edit).setVisible(!selectionMode);
//            optionsMenu.findItem(R.id.account_details_menu_delete).setVisible(!selectionMode);
//
//            optionsMenu.findItem(R.id.delete_transaction).setVisible(selectionMode);
//            optionsMenu.findItem(R.id.confirm_transaction).setVisible(selectionMode);
//            optionsMenu.findItem(R.id.duplicate_transaction).setVisible(tracker.getSelection().size() == 1);
        }
    }
}
