package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.design.widget.TextInputEditText;
import android.support.v4.app.Fragment;
import android.support.v7.app.AppCompatActivity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Budget;
import ru.alexeystarchikov.moneywallet.Models.BudgetType;
import ru.alexeystarchikov.moneywallet.Models.BudgetTypeTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Currency;

public class BudgetFragment extends Fragment {

    private static final String ARG_BUDGET_ID = "BUDGET_ID";

    public static BudgetFragment newInstance(int budgetId) {
        Bundle args = new Bundle();
        args.putInt(ARG_BUDGET_ID, budgetId);

        BudgetFragment fragment = new BudgetFragment();
        fragment.setArguments(args);
        return fragment;
    }

    private static final String FIELD_NAME = "NAME";
    private static final String FIELD_TYPE = "TYPE";
    private static final String FIELD_LIMIT = "LIMIT";

    private Budget mBudget;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int budgetId = getArguments() != null ?
                getArguments().getInt(ARG_BUDGET_ID, 0) :
                0;

        if (getContext() != null) {
            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
            mBudget = budgetId > 0 ? db.getBudgetDao().get(budgetId) : new Budget();
        } else {
            mBudget = new Budget();
        }

        if (savedInstanceState != null) {
            mBudget.setName(savedInstanceState.getString(FIELD_NAME));
            mBudget.setType(BudgetTypeTypeConverter.toEnum(savedInstanceState.getInt(FIELD_TYPE)));
            mBudget.setLimit((BigDecimal)savedInstanceState.getSerializable(FIELD_LIMIT));
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_budget, container, false);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity != null) {
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            }
        }

        TextInputEditText nameInput = view.findViewById(R.id.budget_name);
        nameInput.setText(mBudget.getName());

        Currency mainCurrency;
        if (getContext() != null) {
            MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(getContext().getApplicationContext());
            mainCurrency = db.getCurrencyDao().getMainCurrency();
        } else {
            mainCurrency = new Currency();
        }

        CompoundButton limitButton = (CompoundButton)view.findViewById(R.id.budget_limit);
        limitButton.setText(mainCurrency.amountToText(mBudget.getLimit()));

        return view;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putString(FIELD_NAME, mBudget.getName());
        outState.putInt(FIELD_TYPE, BudgetTypeTypeConverter.toInt(mBudget.getType()));
        outState.putSerializable(FIELD_LIMIT, mBudget.getLimit());
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                if (getActivity() != null) {
                    getActivity().onBackPressed();
                }
                return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
