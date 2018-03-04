package ru.alexeystarchikov.moneywallet;

import android.arch.lifecycle.ViewModelProvider;
import android.arch.lifecycle.ViewModelProviders;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.v4.app.Fragment;
import android.support.v7.app.ActionBar;
import android.support.v7.app.AppCompatActivity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Locale;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.BudgetType;
import ru.alexeystarchikov.moneywallet.ViewModels.BudgetDetailsViewModel;
import ru.alexeystarchikov.moneywallet.helpers.BudgetTypeHelper;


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
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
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
            mViewModel.setBudgetId(getArguments().getInt(ARG_BUDGET_ID));
        }

        mViewModel.getBudget().observe(this, budget -> {
            if (budget != null) {
                if (getActivity() != null) {
                    ActionBar actionBar = ((SingleFragmentActivity)getActivity()).getSupportActionBar();
                    if (actionBar != null) {
                        actionBar.setTitle(
                                String.format(
                                        Locale.getDefault(),
                                        getString(R.string.budget_details_title),
                                        budget.getName()
                                )
                        );
                    }
                }
                BudgetTypeHelper budgetTypeHelper = new BudgetTypeHelper(budget.getType(), budget.getStartDate(), budget.getEndDate());
                if (budget.getType() == BudgetType.Weekly) {
                    SimpleDateFormat sdf = new SimpleDateFormat("EEEE", Locale.getDefault());
                    mPeriodTextView.setText(String.format(
                            Locale.getDefault(),
                            getString(R.string.budget_details_period),
                            sdf.format(budgetTypeHelper.getDateStart()),
                            sdf.format(budgetTypeHelper.getBudgetDateEnd())
                    ));
                } else if (budget.getType() == BudgetType.Monthly) {
                    if (budget.getStartDate() == null && budget.getEndDate() == null) {
                        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
                        mPeriodTextView.setText(sdf.format(budgetTypeHelper.getDateStart()));
                    } else {
                        SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM", Locale.getDefault());
                        mPeriodTextView.setText(String.format(
                                Locale.getDefault(),
                                getString(R.string.budget_details_period),
                                sdf.format(budgetTypeHelper.getDateStart()),
                                sdf.format(budgetTypeHelper.getBudgetDateEnd())
                        ));
                    }
                } else if (budget.getType() == BudgetType.Yearly) {
                    if (budget.getStartDate() == null && budget.getEndDate() == null) {
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy", Locale.getDefault());
                        mPeriodTextView.setText(sdf.format(budgetTypeHelper.getDateStart()));
                    } else {
                        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
                        mPeriodTextView.setText(String.format(
                                Locale.getDefault(),
                                getString(R.string.budget_details_period),
                                sdf.format(budgetTypeHelper.getDateStart()),
                                sdf.format(budgetTypeHelper.getBudgetDateEnd())
                        ));
                    }
                }
            }
        });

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
}
