package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import android.os.Bundle
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoanCalculatorActivity : FragmentActivityBase() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_loan_calculator)
        supportFragmentManager.beginTransaction()
                .add(R.id.loan_options, LoanCalculatorOptionsFragment())
                .commit()
        supportFragmentManager.beginTransaction()
                .add(R.id.loan_chart, LoanCalculatorChartFragment())
                .commit()
    }

    companion object {
        fun newIntent(packageContext: Context?): Intent {
            //intent.putExtra(EXTRA_ACCOUNT_ID, currencyId);
            return Intent(packageContext, LoanCalculatorActivity::class.java)
        }
    }
}
