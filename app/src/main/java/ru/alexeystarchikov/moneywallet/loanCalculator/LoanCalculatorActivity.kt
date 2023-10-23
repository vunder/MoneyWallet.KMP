package ru.alexeystarchikov.moneywallet.loanCalculator

import android.content.Context
import android.content.Intent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.captionBarPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.OptionsContent
import ru.alexeystarchikov.moneywallet.viewModels.LoanCalculatorViewModel

@AndroidEntryPoint
class LoanCalculatorActivity : ComposableActivityBase() {
    private val viewModel: LoanCalculatorViewModel by viewModels()

        setContent {
            AppTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .captionBarPadding(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Options()
                }
            }
        }

//        setContentView(R.layout.activity_loan_calculator)
//        supportFragmentManager.beginTransaction()
//            .replace(R.id.loan_options, LoanCalculatorOptionsFragment())
//            .replace(R.id.loan_chart, LoanCalculatorChartFragment())
//            .commit()
    }

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(
            AppLanguageHelper.changeLanguage(newBase ?: this.applicationContext)
        )
    }

    companion object {
        fun newIntent(packageContext: Context?): Intent {
            //intent.putExtra(EXTRA_ACCOUNT_ID, currencyId);
            return Intent(packageContext, LoanCalculatorActivity::class.java)
        }
    }
}
