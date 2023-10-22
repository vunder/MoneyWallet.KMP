package ru.alexeystarchikov.moneywallet.loanCalculator

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.captionBarPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper.isDarkTheme
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.Options
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@AndroidEntryPoint
class LoanCalculatorActivity : ComponentActivity() {
    //FragmentActivityBase() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AppTheme(isDarkTheme()) {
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
