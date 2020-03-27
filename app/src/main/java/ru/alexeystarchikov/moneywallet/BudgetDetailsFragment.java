package ru.alexeystarchikov.moneywallet;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.disposables.Disposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dao.TransactionDao;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;
import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper;
import ru.alexeystarchikov.moneywallet.helpers.MemoTemplatesHelper;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

import static androidx.core.content.ContextCompat.getColor;

public class BudgetDetailsFragment extends Fragment {

    private static final String ARG_BUDGET_ID = "BUDGET_ID";

    public static BudgetDetailsFragment newInstance(int budgetId) {
        Bundle args = new Bundle();
        args.putInt(ARG_BUDGET_ID, budgetId);

        BudgetDetailsFragment fragment = new BudgetDetailsFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private BudgetDetailsViewModel mViewModel;
    @BindView(R.id.budget_details_period)
    TextView mPeriodTextView;
    @BindView(R.id.budget_details_limit)
    TextView mLimitTextView;
    @BindView(R.id.budget_details_spend_header)
    TextView mSpendHeaderTextView;
    @BindView(R.id.budget_details_spend)
    TextView mSpendTextView;
    @BindView(R.id.budget_details_left_header)
    TextView mLeftHeaderTextView;
    @BindView(R.id.budget_details_left)
    TextView mLeftTextView;
    @BindView(R.id.budget_details_percent)
    TextView mPercentTextView;
    @BindView(R.id.budget_details_progress)
    ProgressBar mProgressProgressBar;
    @BindView(R.id.budget_details_transactions)
    RecyclerView mTransactionsRV;
    @BindView(R.id.budget_details_edit)
    FloatingActionButton mEditButton;
    private Unbinder mUnbinder;
    private Disposable mDisposable;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        mViewModel = new ViewModelProvider(this, mViewModelFactory).get(BudgetDetailsViewModel.class);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_budget_details, container, false);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
        }

        mUnbinder = ButterKnife.bind(this, view);

        if (getArguments() != null) {
            mDatabase.getBudgetDao().getLive(getArguments().getInt(ARG_BUDGET_ID)).observe(getViewLifecycleOwner(), budget -> {
                if (budget != null) {
                    mViewModel.setBudget(budget);
                    if (getActivity() != null) {
                        ActionBar actionBar = ((SingleFragmentActivity) getActivity()).getSupportActionBar();
                        if (actionBar != null) {
                            actionBar.setTitle(
                                    String.format(
                                            Locale.getDefault(),
                                            getString(R.string.budget_details_title),
                                            budget.getName().replace("\"", "\\\"")
                                    )
                            );
                        }
                    }
                }
            });
            mDisposable = RxView.clickEvents(mEditButton)
                    .subscribe(o -> {
                        Intent budgetIntent = BudgetActivity.newIntent(getContext(), getArguments().getInt(ARG_BUDGET_ID));
                        startActivity(budgetIntent);
                    });
        }

        BudgetTransactionsAdapter adapter = new BudgetTransactionsAdapter(mDatabase.getTransactionDao());
        mTransactionsRV.setLayoutManager(new LinearLayoutManager(getContext()));
        mTransactionsRV.setAdapter(adapter);

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mViewModel.period().observe(getViewLifecycleOwner(), mPeriodTextView::setText);
        mViewModel.limit().observe(getViewLifecycleOwner(), mLimitTextView::setText);
        mViewModel.spendHeader().observe(getViewLifecycleOwner(), mSpendHeaderTextView::setText);
        mViewModel.spend().observe(getViewLifecycleOwner(), mSpendTextView::setText);
        mViewModel.leftHeader().observe(getViewLifecycleOwner(), mLeftHeaderTextView::setText);
        mViewModel.left().observe(getViewLifecycleOwner(), mLeftTextView::setText);
        mViewModel.progress().observe(getViewLifecycleOwner(), x -> {
            mProgressProgressBar.setProgress(x.intValue());
            mPercentTextView.setText(String.format(Locale.getDefault(), "%.2f%%", x));
        });

        BudgetTransactionsAdapter adapter = (BudgetTransactionsAdapter) mTransactionsRV.getAdapter();
        if (adapter != null) {
            mViewModel.transactions().observe(getViewLifecycleOwner(), adapter::setData);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();

        super.onDestroyView();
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

    private class TransactionHolder extends RecyclerView.ViewHolder
            implements View.OnClickListener {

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
        private SimpleDateFormat mTimeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        private boolean mShowTime;

        TransactionHolder(LayoutInflater inflater, ViewGroup parent, boolean showTime) {
            super(inflater.inflate(R.layout.list_item_transaction, parent, false));

            itemView.setOnClickListener(this);
            //mIconTextView = itemView.findViewById(R.id.transaction_icon);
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
                         Dictionary<Integer, Currency> currencies,
                         Dictionary<Integer, String> accounts,
                         Dictionary<Integer, String> receivers,
                         Dictionary<Integer, String> categories,
                         Dictionary<Integer, String> projects,
                         boolean hasSplits,
                         boolean hasLocation,
                         boolean hasImages) {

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
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM", Locale.getDefault());
            mDateTextView.setText(dateFormat.format(transaction.getDate()));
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
            mAccountTextView.setText(accounts.get(transaction.getAccountId()));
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
                if (hasSplits) {
                    mProjectTextView.setText(getString(R.string.has_splits_text));
                    mProjectTextView.setVisibility(View.VISIBLE);
                } else {
                    mProjectTextView.setVisibility(View.GONE);
                }
            }
            String memo = transaction.getMemo() != null ? transaction.getMemo().trim() : "";
            if (memo.length() > 0) {
                memo = MemoTemplatesHelper.processTemplates(getContext(), memo,
                        transaction.getDate());
                mMemoTextView.setText(memo);
                mMemoTextView.setVisibility(View.VISIBLE);
            } else {
                mMemoTextView.setVisibility(View.GONE);
            }
        }

        @Override
        public void onClick(View view) {
        }

    }

    private class BudgetTransactionsAdapter extends RecyclerView.Adapter<TransactionHolder> {

        private TransactionDao mTransactionsDao;
        private List<Transaction> mTransactions;
        private Dictionary<Integer, Currency> mCurrencies = new Hashtable<>();
        private Dictionary<Integer, String> mAccounts = new Hashtable<>();
        private Dictionary<Integer, String> mReceivers = new Hashtable<>();
        private Dictionary<Integer, String> mCategories = new Hashtable<>();
        private Dictionary<Integer, String> mProjects = new Hashtable<>();
        private boolean showTime;

        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        BudgetTransactionsAdapter(TransactionDao transactionsDao) {
            mTransactionsDao = transactionsDao;
            if (getActivity() != null) {
                this.showTime = PreferenceManager.getDefaultSharedPreferences(getActivity()).getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false);
            } else {
                this.showTime = false;
            }
        }

        @Override
        public int getItemCount() {
            return mTransactions != null ? mTransactions.size() : 0;
        }

        @Override
        public void onBindViewHolder(@NonNull TransactionHolder holder, int position) {
            Transaction transaction = mTransactions.get(position);
            if (transaction == null)
                return;

            boolean hasSplits = false;
            boolean hasLocation = mTransactionsDao.hasLocation(transaction.getId());
            boolean hasImages = mTransactionsDao.hasImages(transaction.getId());
            processCurrencyForAccount(transaction.getAccountId(), mDatabase);
            processAccount(transaction.getAccountId(), mDatabase);
            if (transaction.getReceiverId() != null) {
                processReceiver(transaction.getReceiverId(), mDatabase);
            }
            if (transaction.getCategoryId() != null) {
                processCategory(transaction.getCategoryId(), mDatabase);
            } else {
                hasSplits = mTransactionsDao.hasSplits(transaction.getId());
            }
            if (transaction.getProjectId() != null) {
                processProject(transaction.getProjectId(), mDatabase);
            }

            holder.bind(transaction, mCurrencies, mAccounts, mReceivers, mCategories, mProjects,
                    hasSplits, hasLocation, hasImages);
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(holder.getAdapterPosition());
                return false;
            });
        }

        @NonNull
        @Override
        public TransactionHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new TransactionHolder(layoutInflater, parent, showTime);
        }

        public void setData(List<Transaction> transactions) {
            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(transactions, mTransactions));
            mTransactions = transactions;
            diffResult.dispatchUpdatesTo(this);
        }

        private void processCurrencyForAccount(int accountId, MoneyWalletDatabase db) {
            Currency currency = mCurrencies.get(accountId);
            if (currency == null) {
                currency = db.getCurrencyDao().getForAccount(accountId);
                if (getContext() != null) {
                    boolean preserveDecimals = PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false);
                    currency.setPreserveDecimals(preserveDecimals);
                }
                mCurrencies.put(accountId, currency);
            }
        }

        private void processAccount(int accountId, MoneyWalletDatabase db) {
            String account = mAccounts.get(accountId);
            if (account == null) {
                account = db.getAccountDao().get(accountId).getName();
                mAccounts.put(accountId, account);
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

        private class MyDiffCallback extends DiffUtil.Callback {

            List<Transaction> mOldTransactions;
            List<Transaction> mNewTransactions;

            MyDiffCallback(List<Transaction> newPersons, List<Transaction> oldPersons) {
                this.mNewTransactions = newPersons;
                this.mOldTransactions = oldPersons;
            }

            @Override
            public int getOldListSize() {
                return mOldTransactions != null ? mOldTransactions.size() : 0;
            }

            @Override
            public int getNewListSize() {
                return mNewTransactions != null ? mNewTransactions.size() : 0;
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return mOldTransactions.get(oldItemPosition).getId() == mNewTransactions.get(newItemPosition).getId();
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                return mOldTransactions.get(oldItemPosition).equals(mNewTransactions.get(newItemPosition));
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
