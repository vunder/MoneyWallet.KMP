package ru.alexeystarchikov.moneywallet;

import android.app.Activity;
import android.app.AlertDialog;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.paging.LivePagedListBuilder;
import androidx.paging.PagedList;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import org.greenrobot.eventbus.EventBus;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import androidx.paging.PagedListAdapter;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.schedulers.Schedulers;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.AccountType;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.ReviewType;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionFilterModeEnum;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxSearchView;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView;
import ru.alexeystarchikov.moneywallet.Services.Notifications.ModelFactory;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationPair;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionsListViewModel;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper;

import static androidx.core.content.ContextCompat.getColor;
import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class TransactionListFragment extends Fragment {

    private static final String ARG_REVIEW_TYPE = TransactionListFragment.class.getName() + ".REVIEW_TYPE";
//    private static final String FILTER_FIELD = TransactionListFragment.class.getName() + ".FILTER";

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
    private TransactionsListViewModel mViewModel;

    private ReviewType mReviewType;
    private RecyclerView mTransactionRecyclerView;
    private TransactionListFragment.TransactionAdapter mAdapter;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private Menu mOptionsMenu;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(TransactionsListViewModel.class);
        }

        if (getArguments() != null) {
            mReviewType = ReviewType.values()[getArguments().getInt(ARG_REVIEW_TYPE)];
        } else {
            mReviewType = ReviewType.MonthExpense;
        }

        if (getActivity() != null) {
            ActionBar actionBar = ((SingleFragmentActivity)getActivity()).getSupportActionBar();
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

//        if (savedInstanceState != null) {
//            mViewModel.setFilter(
//                    TransactionFilterModeEnum.values()[savedInstanceState.getInt(FILTER_FIELD, TransactionFilterModeEnum.None.ordinal())]
//            );
//        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        //outState.putInt(FILTER_FIELD, mFilter.ordinal());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction_list, container, false);
        mTransactionRecyclerView = view.findViewById(R.id.transaction_recycler_view);
        mTransactionRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        FloatingActionButton fab = view.findViewById(R.id.transactions_add_transaction);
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
        compositeDisposable.add(RxView.clickEvents(view.findViewById(R.id.transactions_add_transaction))
                .subscribe(o -> {
                    Intent transactionIntent = TransactionActivity.newIntent(getContext());
                    startActivity(transactionIntent);
                }));

        mViewModel.filter().observe(this, filter -> {
            String query = "";
            if (mOptionsMenu != null) {
                MenuItem item = mOptionsMenu.findItem(R.id.list_transaction_menu_search);
                if (item != null) {
                    SearchView searchView = (SearchView) item.getActionView();
                    if (searchView != null) {
                        query = searchView.getQuery().toString();
                    }
                }
            }
            updateUI(query, filter);
        });

        return view;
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
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        int position;
        try {
            position = mAdapter.getPosition();
        } catch (Exception e) {
            e.printStackTrace();
            return super.onContextItemSelected(item);
        }
        Transaction transaction = mAdapter.getCurrentList() != null ? mAdapter.getCurrentList().get(position) : null;
        if (transaction != null) {
            switch (item.getItemId()) {
                case R.id.transaction_item_menu_edit:
                    Intent transactionIntent = TransactionActivity.newIntent(getContext(), transaction.getId());
                    startActivity(transactionIntent);
                    return true;
                case R.id.transaction_item_menu_delete:
                    Currency currency = mDatabase.getCurrencyDao().getForAccount(transaction.getAccountId());
                    new AlertDialog.Builder(getContext())
                            .setTitle(R.string.transaction_delete_title)
                            .setMessage(
                                    String.format(
                                            getString(R.string.transaction_delete_message),
                                            currency.amountToText(transaction.getAmount()),
                                            new SimpleDateFormat(
                                                    "dd.MM.yyyy",
                                                    Locale.getDefault()
                                            ).format(transaction.getDate())
                                    )
                            )
                            .setCancelable(true)
                            .setPositiveButton(R.string.dialog_yes, (d, w) ->
                            {
                                TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
                                EventBus.getDefault().post(new TransactionNotificationPair(oldTransactionNotification, null));
                                Account account = mDatabase.getAccountDao().get(transaction.getAccountId());
                                account.setBalance(account.getBalance().subtract(transaction.getAmount()));
                                mDatabase.getAccountDao().update(account);
                                if (transaction.getOtherTransactionId() != null) {
                                    Transaction otherTransaction = mDatabase.getTransactionDao().get(transaction.getOtherTransactionId());
                                    account = mDatabase.getAccountDao().get(otherTransaction.getAccountId());
                                    account.setBalance(account.getBalance().subtract(otherTransaction.getAmount()));
                                    mDatabase.getAccountDao().update(account);
                                }
                                mDatabase.getTransactionDao().removeTransaction(transaction);
                                mAdapter.notifyDataSetChanged();

                                Activity activity = getActivity();
                                if (activity != null) {
                                    PreferencesHelper.resetReview(activity);
                                    WidgetHelper.updateWidgets(activity);
                                }
                            })
                            .setNegativeButton(R.string.dialog_no, null)
                            .show();
                    return true;
                case R.id.transaction_item_menu_confirm:
                    TransactionNotification oldTransactionNotification = ModelFactory.toNotification(mDatabase, transaction);
                    transaction.setConfirmed(true);
                    TransactionDao transactionDao = mDatabase.getTransactionDao();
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
                    mAdapter.notifyDataSetChanged();
                    return true;
                case R.id.transaction_item_menu_duplicate:
                    transactionIntent = TransactionActivity.newIntent(getContext(), transaction.getId(), true);
                    startActivity(transactionIntent);
                    return true;
//                case R.id.transaction_item_menu_schedule:
//                    return true;
            }
        }
        return super.onContextItemSelected(item);
    }

    private void updateUI(String searchText, TransactionFilterModeEnum filter) {
        //Getting list of transactions and initializing RecyclerView
        TransactionDao transactionsDao = mDatabase.getTransactionDao();
        if (mAdapter != null && mAdapter.transactionsList != null) {
            mAdapter.transactionsList.removeObservers(this);
        }
        mAdapter = new TransactionAdapter(transactionsDao, searchText, filter);
        mAdapter.transactionsList.observe(this, pagedList ->
        {
            mAdapter.submitList(pagedList);
            //TODO: Add "No transactions" text in case there is no transactions
//            view.findViewById(R.id.account_details_no_transactions).setVisibility(
//                    mDatabase.getTransactionDao()
//                            .getCountForAccount(mAccount.getId()) == 0 ?
//                            View.VISIBLE :
//                            View.GONE
//            );
        });
        mTransactionRecyclerView.setAdapter(mAdapter);
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        inflater.inflate(R.menu.menu_list_transaction, menu);
        mOptionsMenu = menu;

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
        SearchView searchView = (SearchView)menuItem.getActionView();
        compositeDisposable.add(RxSearchView.queryTextChangeEvents(searchView)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(text -> updateUI(text, mViewModel.filter().getValue())));

        mViewModel.filter().observe(this, filter -> {
            switch (filter) {
                case None:
                    mOptionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_none_white);
                    mOptionsMenu.findItem(R.id.menu_filter_none).setChecked(true);
                    break;
                case NotConfirmedOnly:
                    mOptionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_not_confirmed_white);
                    mOptionsMenu.findItem(R.id.menu_filter_not_confirmed).setChecked(true);
                    break;
                case ConfirmedOnly:
                    mOptionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_confirmed_white);
                    mOptionsMenu.findItem(R.id.menu_filter_confirmed).setChecked(true);
                    break;
                case ExcludeTransfers:
                    mOptionsMenu.findItem(R.id.list_transaction_menu_filter).setIcon(R.drawable.ic_filter_no_transfers_white);
                    mOptionsMenu.findItem(R.id.menu_filter_no_transfers).setChecked(true);
                    break;
            }
        });
    }

    private class TransactionHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private Transaction mTransaction;
        private TextView mDateTextView;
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

        TransactionHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_transaction, parent, false));

            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
            //mIconTextView = itemView.findViewById(R.id.transaction_icon);
            mDateTextView = itemView.findViewById(R.id.transaction_date);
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
        }

        public void bind(Transaction transaction,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> receivers,
                         Dictionary<Integer, String> categories,
                         Dictionary<Integer, String> projects,
                         boolean hasSplits,
                         boolean hasLocation,
                         boolean hasImages) {
            mTransaction = transaction;

            mTypeIcon.setImageResource(
                    transaction.getAmount().compareTo(BigDecimal.ZERO) > 0 ?
                            R.drawable.ic_arrow_income_24dp :
                            R.drawable.ic_arrow_expense_24dp);
            mLocationIcon.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
            mImagesIcon.setVisibility(hasImages ? View.VISIBLE : View.GONE);
            mConfirmIcon.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
            int year = DateTimeHelper.getYear(mTransaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(String.format(Locale.getDefault(), "%d", year));//Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
            mDateTextView.setText(dateFormat.format(mTransaction.getDate()));
            if (mTransaction.getNumber() != null && mTransaction.getNumber().trim().length() > 0) {
                mNumberTextView.setVisibility(View.VISIBLE);
                mNumberTextView.setText(mTransaction.getNumber().trim());
            } else {
                mNumberTextView.setVisibility(View.GONE);
            }
            mAmountTextView.setText(currencies.get(mTransaction.getAccountId()).amountToText(mTransaction.getAmount()));
            if (getContext() != null) {
                if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0) {
                    mAmountTextView.setTextColor(getColor(getContext(), R.color.amountNegative));
                } else {
                    mAmountTextView.setTextColor(getColor(getContext(), R.color.amountPositive));
                }
            }
            mAccountTextView.setText(accounts.get(mTransaction.getAccountId()));
            if (mTransaction.getReceiverId() != null) {
                mReceiverTextView.setText(receivers.get(mTransaction.getReceiverId()));
                mReceiverTextView.setVisibility(View.VISIBLE);
            } else {
                mReceiverTextView.setVisibility(View.GONE);
            }
            if (mTransaction.getCategoryId() != null) {
                mCategoryTextView.setText(categories.get(mTransaction.getCategoryId()));
                mCategoryTextView.setVisibility(View.VISIBLE);
            } else {
                if (hasSplits) {
                    mCategoryTextView.setText(getString(R.string.has_splits_text));
                    mCategoryTextView.setVisibility(View.VISIBLE);
                } else {
                    mCategoryTextView.setVisibility(View.GONE);
                }
            }
            if (mTransaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(mTransaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                if (hasSplits) {
                    mProjectTextView.setText(getString(R.string.has_splits_text));
                    mProjectTextView.setVisibility(View.VISIBLE);
                } else {
                    mProjectTextView.setVisibility(View.GONE);
                }
            }
            String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                memo = MemoTemplatesHelper.processTemplates(getContext(), memo,
                        mTransaction.getDate());
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
        }

        @Override
        public void onClick(View view) {
            Intent transactionIntent = TransactionActivity.newIntent(getContext(), mTransaction.getId());
            startActivity(transactionIntent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_transaction_item, contextMenu);
                MenuItem confirmMenuItem = contextMenu.findItem(R.id.transaction_item_menu_confirm);
                if (confirmMenuItem != null) {
                    confirmMenuItem.setVisible(!mTransaction.isConfirmed());
                }
            }
        }

    }

    private class TransferHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener, View.OnCreateContextMenuListener {

        private Transaction mTransaction;
        private Transaction mOtherTransaction;
        private TextView mDateTextView;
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

        TransferHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_transaction_transfer, parent, false));

            itemView.setOnClickListener(this);
            itemView.setOnCreateContextMenuListener(this);
            //mIconTextView = itemView.findViewById(R.id.transaction_icon);
            mDateTextView = itemView.findViewById(R.id.transfer_date);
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
            mConfirmIcon = itemView.findViewById(R.id.transfer_icon_сonfirm);
        }

        public void bind(Transaction transaction,
                         Transaction otherTransaction,
                         MoneyWalletDatabase db,
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> projects,
                         boolean hasLocation,
                         boolean hasImages) {
            mTransaction = transaction;
            mOtherTransaction = otherTransaction;

            mLocationIcon.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
            mImagesIcon.setVisibility(hasImages ? View.VISIBLE : View.GONE);
            mConfirmIcon.setVisibility(transaction.isConfirmed() ? View.VISIBLE : View.GONE);
            int year = DateTimeHelper.getYear(mTransaction.getDate());
            if (year != DateTimeHelper.getYear()) {
                mYearTextView.setText(String.format(Locale.getDefault(), "%d", year));//Integer.toString(year));
                mYearTextView.setVisibility(View.VISIBLE);
            } else {
                mYearTextView.setVisibility(View.GONE);
            }
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
            mDateTextView.setText(dateFormat.format(mTransaction.getDate()));
            if (mTransaction.getNumber() != null && mTransaction.getNumber().trim().length() > 0) {
                mNumberTextView.setVisibility(View.VISIBLE);
                mNumberTextView.setText(mTransaction.getNumber().trim());
            } else {
                mNumberTextView.setVisibility(View.GONE);
            }
            mAmountTextView.setText(currencies.get(mTransaction.getAccountId()).amountToText(mTransaction.getAmount()));
            mAccountTextView.setText(accounts.get(mTransaction.getAccountId()));
            Account account = db.getAccountDao().get(mTransaction.getAccountId());
            if (account != null && account.getType() == AccountType.Loan) {
                if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                    mSourceTextView.setText(
                            getString(R.string.transfer_from_debt_to_account_positive)
                    );
                } else {
                    mSourceTextView.setText(
                            getString(R.string.transfer_from_debt_to_account_negative)
                    );
                }
                mDestTextView.setText(
                        String.format(
                                "[%s]",
                                accounts.get(mOtherTransaction.getAccountId())
                        )
                );
            } else if (mOtherTransaction != null) {
                if (db.getTransactionDao().getTransactionAccountType(mOtherTransaction.getAccountId())
                        == AccountType.Loan) {
                    if (mTransaction.getAmount().compareTo(BigDecimal.ZERO) > 0) {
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
                                    accounts.get(mOtherTransaction.getAccountId())
                            )
                    );
                } else {
                    mDestTextView.setText(
                            String.format(
                                    getString(mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? R.string.transfer_source : R.string.transfer_dest),
                                    accounts.get(mTransaction.getAccountId())
                            )
                    );
                    mSourceTextView.setText(
                            String.format(
                                    getString(mTransaction.getAmount().compareTo(BigDecimal.ZERO) < 0 ? R.string.transfer_dest : R.string.transfer_source),
                                    accounts.get(mOtherTransaction.getAccountId())
                            )
                    );
                }
            }

            if (mTransaction.getProjectId() != null) {
                mProjectTextView.setText(projects.get(mTransaction.getProjectId()));
                mProjectTextView.setVisibility(View.VISIBLE);
            } else {
                mProjectTextView.setVisibility(View.GONE);
            }
            String memo = mTransaction.getMemo() != null ? mTransaction.getMemo().trim().replace("\r", "\r\n").replace("\r\n\n", "\r\n") : "";
            if (memo.length() > 0) {
                if (getContext() != null) {
                    memo = MemoTemplatesHelper.processTemplates(getContext(), memo,
                            mTransaction.getDate());
                }
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
        }

        @Override
        public void onClick(View view) {
            Intent transactionIntent = TransactionActivity.newIntent(getContext(), mTransaction.getId());
            startActivity(transactionIntent);
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view,
                                        ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_transaction_item, contextMenu);
                MenuItem confirmMenuItem = contextMenu.findItem(R.id.transaction_item_menu_confirm);
                if (confirmMenuItem != null) {
                    confirmMenuItem.setVisible(!mTransaction.isConfirmed());
                }
            }
        }

    }

    private class TransactionAdapter extends PagedListAdapter<Transaction, RecyclerView.ViewHolder> {

        private TransactionDao mTransactionsDao;
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
        private Dictionary<Integer, String> mAccounts = new Hashtable<>();
        private Dictionary<Integer, String> mReceivers = new Hashtable<>();
        private Dictionary<Integer, String> mCategories = new Hashtable<>();
        private Dictionary<Integer, String> mProjects = new Hashtable<>();

        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        final LiveData<PagedList<Transaction>> transactionsList;

        TransactionAdapter(TransactionDao transactionsDao, String searchText, TransactionFilterModeEnum filter) {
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

            mTransactionsDao = transactionsDao;
            PagedList.Config pagedListConfig =
                    (new PagedList.Config.Builder())
                            .setEnablePlaceholders(true)
                            .setPrefetchDistance(50)
                            .setPageSize(50)
                            .setInitialLoadSizeHint(20)
                            .build();
            transactionsList = (new LivePagedListBuilder<>(mTransactionsDao.getReviewTransactions(mReviewType, searchText, filter), pagedListConfig))
                    .build();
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
                mCategories.put(categoryId, category);
            }
        }

        private void processProject(int projectId, MoneyWalletDatabase db) {
            String project = mProjects.get(projectId);
            if (project == null) {
                project = db.getProjectDao().get(projectId).getFullName();
                mProjects.put(projectId, project);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, final int position) {
            Transaction transaction = getItem(position);
            if (transaction == null)
                return;

            Transaction otherTransaction = null;
            boolean hasSplits = false;
            boolean hasLocation = mTransactionsDao.hasLocation(transaction.getId());
            boolean hasImages = mTransactionsDao.hasImages(transaction.getId());
            processCurrencyForAccount(transaction.getAccountId(), mDatabase);
            processAccount(transaction.getAccountId(), mDatabase);
            if (transaction.getOtherTransactionId() != null) {
                otherTransaction = mTransactionsDao.get(transaction.getOtherTransactionId());
                if (otherTransaction != null) {
                    processCurrencyForAccount(otherTransaction.getAccountId(), mDatabase);
                    processAccount(otherTransaction.getAccountId(), mDatabase);
                    if (otherTransaction.getProjectId() != null) {
                        processProject(otherTransaction.getProjectId(), mDatabase);
                    }
                }
            } else {
                if (transaction.getReceiverId() != null) {
                    processReceiver(transaction.getReceiverId(), mDatabase);
                }
                if (transaction.getCategoryId() != null) {
                    processCategory(transaction.getCategoryId(), mDatabase);
                } else {
                    hasSplits = mTransactionsDao.hasSplits(transaction.getId());
                }
            }
            if (transaction.getProjectId() != null) {
                processProject(transaction.getProjectId(), mDatabase);
            }
            if (holder instanceof TransactionHolder) {
                ((TransactionHolder) holder).bind(transaction, mCurrencies, mAccounts, mReceivers, mCategories,
                        mProjects, hasSplits, hasLocation, hasImages);
            } else {
                ((TransferHolder) holder).bind(transaction, otherTransaction, mDatabase, mCurrencies, mAccounts,
                        mProjects, hasLocation, hasImages);
            }
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            RecyclerView.ViewHolder viewHolder;
            if (viewType == 1) {
                viewHolder = new TransferHolder(layoutInflater, parent);
            } else {
                viewHolder = new TransactionHolder(layoutInflater, parent);
            }
            viewHolder.itemView.setOnLongClickListener(v -> {
                setPosition(viewHolder.getAdapterPosition());
                return false;
            });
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

    }

}
