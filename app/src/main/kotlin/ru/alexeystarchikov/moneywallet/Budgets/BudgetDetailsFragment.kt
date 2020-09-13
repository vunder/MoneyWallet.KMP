package ru.alexeystarchikov.moneywallet.Budgets;

import androidx.appcompat.app.ActionBar;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.Locale;

import javax.inject.Inject;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RecyclerView.TransactionAdapter;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxView;
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;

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
    MoneyWalletDatabase database;
    @Inject
    ViewModelProvider.Factory viewModelFactory;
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
    @BindView(R.id.budget_details_statistics)
    RecyclerView statisticsRecyclerView;
    @BindView(R.id.left_with_periods_title)
    TextView leftWithPeriodsTitleTextView;
    @BindView(R.id.left_with_periods_value)
    TextView leftWithPeriodsValueTextView;
    @BindView(R.id.budget_details_transactions)
    RecyclerView mTransactionsRV;
    @BindView(R.id.budget_details_edit)
    FloatingActionButton mEditButton;
    private BudgetDetailsViewModel viewModel;
    private Unbinder unbinder;
    private TransactionAdapter adapter;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            viewModel = new ViewModelProvider(getActivity(), viewModelFactory).get(BudgetDetailsViewModel.class);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_budget_details, container, false);

        unbinder = ButterKnife.bind(this, view);

        if (getArguments() != null) {
            database.getBudgetDao().getLive(getArguments().getInt(ARG_BUDGET_ID)).observe(getViewLifecycleOwner(), budget -> {
                if (budget != null) {
                    viewModel.setBudget(budget);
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
            RxView.clickEvents(mEditButton)
                    .doOnNext(o -> {
                        Intent budgetIntent = BudgetActivity.Companion.newIntent(getContext(), getArguments().getInt(ARG_BUDGET_ID));
                        startActivity(budgetIntent);
                    })
                    .subscribe();
        }

        mTransactionsRV.setLayoutManager(new LinearLayoutManager(getContext()));

        statisticsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel.period().observe(getViewLifecycleOwner(), mPeriodTextView::setText);
        viewModel.limit().observe(getViewLifecycleOwner(), mLimitTextView::setText);
        viewModel.spendHeader().observe(getViewLifecycleOwner(), mSpendHeaderTextView::setText);
        viewModel.spend().observe(getViewLifecycleOwner(), mSpendTextView::setText);
        viewModel.leftHeader().observe(getViewLifecycleOwner(), mLeftHeaderTextView::setText);
        viewModel.left().observe(getViewLifecycleOwner(), mLeftTextView::setText);
        viewModel.progress().observe(getViewLifecycleOwner(), x -> {
            mProgressProgressBar.setProgress(x.intValue());
            mPercentTextView.setText(String.format(Locale.getDefault(), "%.2f%%", x));
        });

        viewModel.transactions().observe(getViewLifecycleOwner(), factory -> {
            if (adapter != null && adapter.mTransactionsList != null) {
                adapter.mTransactionsList.removeObservers(getViewLifecycleOwner());
            }
            adapter = new TransactionAdapter(
                    getActivity(),
                    database,
                    factory,
                    null,
                    null
            );
            adapter.mTransactionsList.observe(getViewLifecycleOwner(), pagedList ->
                    adapter.submitList(pagedList));
            mTransactionsRV.setAdapter(adapter);
        });
        BudgetStatisticsAdapter statisticsAdapter = new BudgetStatisticsAdapter();
        statisticsRecyclerView.setAdapter(statisticsAdapter);
        viewModel.statistics().observe(getViewLifecycleOwner(), statisticsAdapter::setItems);
        viewModel.leftWithPeriodsHeader().observe(getViewLifecycleOwner(), text -> {
            leftWithPeriodsTitleTextView.setVisibility(StringUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
            leftWithPeriodsTitleTextView.setText(text);
        });
        viewModel.leftWithPeriodsValue().observe(getViewLifecycleOwner(), text -> {
            leftWithPeriodsValueTextView.setVisibility(StringUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
            if (getContext() != null && !StringUtils.isEmpty(text)) {
                leftWithPeriodsValueTextView.setText(text);
                leftWithPeriodsValueTextView.setTextColor(getColor(
                        getContext(),
                        text.startsWith("+")
                                ? R.color.amountPositive
                                : R.color.amountNegative)
                );
            }
        });
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }
}
