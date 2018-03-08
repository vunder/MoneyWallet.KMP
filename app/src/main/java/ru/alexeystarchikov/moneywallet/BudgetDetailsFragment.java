package ru.alexeystarchikov.moneywallet;

import android.arch.lifecycle.ViewModelProvider;
import android.arch.lifecycle.ViewModelProviders;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v7.app.ActionBar;
import android.support.v7.app.AppCompatActivity;
import android.support.v7.widget.LinearLayoutManager;
import android.support.v7.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;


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
    @BindView(R.id.budget_details_spend)
    TextView mSpendTextView;
    @BindView(R.id.budget_details_left)
    TextView mLeftTextView;
    @BindView(R.id.budget_details_progress)
    ProgressBar mProgressProgressBar;
    private Unbinder mUnbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }

        mViewModel = ViewModelProviders.of(this, mViewModelFactory).get(BudgetDetailsViewModel.class);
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
            mDatabase.getBudgetDao().getLive(getArguments().getInt(ARG_BUDGET_ID)).observe(this, budget -> {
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
        }
        mViewModel.period().observe(this, mPeriodTextView::setText);
        mViewModel.limit().observe(this, mLimitTextView::setText);
        mViewModel.spend().observe(this, mSpendTextView::setText);
        mViewModel.left().observe(this, mLeftTextView::setText);
        mViewModel.progress().observe(this, mProgressProgressBar::setProgress);

        BudgetTransactionsAdapter adapter = new BudgetTransactionsAdapter(null);
        RecyclerView recyclerView = view.findViewById(R.id.budget_details_transactions);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
        mViewModel.transactions().observe(this, adapter::setData);

        return view;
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

        TransactionHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_transaction, parent, false));

            itemView.setOnClickListener(this);
            mDateTextView = itemView.findViewById(R.id.transaction_date);
//            mNameTextView = itemView.findViewById(R.id.budget_name);
//            mPeriodTextView = itemView.findViewById(R.id.budget_period);
//            mLimitTextView = itemView.findViewById(R.id.budget_limit);
//            mBalanceTextView = itemView.findViewById(R.id.budget_balance);
//            mProgressBar = itemView.findViewById(R.id.budget_progress);
        }

        public void bind(Transaction transaction) {
            mDateTextView.setText(transaction.getDate().toString());
        }


        @Override
        public void onClick(View view) {

        }

    }

    private class BudgetTransactionsAdapter extends RecyclerView.Adapter<TransactionHolder> {

        private List<Transaction> mTransactions;

        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        BudgetTransactionsAdapter(List<Transaction> transactions) {
            mTransactions = transactions;
        }

        @Override
        public int getItemCount() {
            return mTransactions != null ? mTransactions.size() : 0;
        }

        @Override
        public void onBindViewHolder(TransactionHolder holder, int position) {
            Transaction transaction = mTransactions.get(position);
            holder.bind(transaction);
            holder.itemView.setOnLongClickListener(v -> {
                setPosition(position);
                return false;
            });
        }

        @Override
        public void onViewRecycled(TransactionHolder holder) {
            holder.itemView.setOnLongClickListener(null);
            super.onViewRecycled(holder);
        }

        @Override
        public TransactionHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            return new TransactionHolder(layoutInflater, parent);
        }

        public void setData(List<Transaction> transactions) {
            mTransactions = transactions;
            notifyDataSetChanged();
        }
    }

}
