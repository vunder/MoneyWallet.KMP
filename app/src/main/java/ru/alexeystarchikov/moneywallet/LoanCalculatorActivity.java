package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import androidx.annotation.Nullable;

import androidx.fragment.app.FragmentManager;

public class LoanCalculatorActivity extends FragmentActivityBase {

    public static Intent newIntent(Context packageContext) {
        //intent.putExtra(EXTRA_ACCOUNT_ID, currencyId);
        return new Intent(packageContext, LoanCalculatorActivity.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_loan_calculator);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        FragmentManager fm = getSupportFragmentManager();
        fm.beginTransaction()
                .add(R.id.loan_options, new LoanCalculatorOptionsFragment())
                .commit();
        fm.beginTransaction()
                .add(R.id.loan_chart, new LoanCalculatorChartFragment())
                .commit();
    }
}
