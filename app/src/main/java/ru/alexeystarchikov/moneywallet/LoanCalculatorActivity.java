package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.support.annotation.Nullable;
import android.support.v4.app.FragmentManager;
import android.support.v7.app.AppCompatActivity;
import android.view.MenuItem;

import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;

public class LoanCalculatorActivity extends AppCompatActivity {

    public static Intent newIntent(Context packageContext) {
        //intent.putExtra(EXTRA_ACCOUNT_ID, currencyId);
        return new Intent(packageContext, LoanCalculatorActivity.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppThemeHelper.changeTheme(this);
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

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                onBackPressed();
                return true;
        }
        return super.onOptionsItemSelected(item);
    }

}
