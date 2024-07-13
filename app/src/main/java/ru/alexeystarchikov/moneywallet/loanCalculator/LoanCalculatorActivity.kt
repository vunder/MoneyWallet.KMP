package ru.alexeystarchikov.moneywallet.loanCalculator

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.ChartSection
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.OptionsSection
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

@AndroidEntryPoint
class LoanCalculatorActivity : ComposableActivityBase() {
    private val viewModel: LoanCalculatorViewModel by viewModels()
    private val formatter =
        (NumberFormat.getNumberInstance(Locale.getDefault()) as DecimalFormat).apply {
            applyPattern("#,###.##")
        }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun ScreenContent() {
        Scaffold(
            modifier = Modifier
                .fillMaxSize(),
            topBar = {
                TopAppBar(
                    colors = topAppBarColorsDefault(),
                    title = { Text(text = stringResource(id = R.string.loan_calculator_title)) },
                    navigationIcon = {
                        IconButton(onClick = { onBackPressedDispatcher.onBackPressed() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        }
                    }
                )
            }
        ) { innerPaddings ->
            if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT)
                Column(
                    modifier = Modifier
                        .padding(innerPaddings)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    OptionsSection(
                        modifier = Modifier
                            .fillMaxWidth(),
                        viewModel = viewModel,
                        formatValue = { formatter.format(it) }
                    )

                    ChartSection(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        viewModel = viewModel
                    )
                }
            else
                Row(
                    modifier = Modifier
                        .padding(innerPaddings)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    OptionsSection(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f),
                        viewModel = viewModel,
                        formatValue = { formatter.format(it) }
                    )

                    ChartSection(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(2f),
                        viewModel = viewModel
                    )
                }
        }
    }


    companion object {
        fun newIntent(packageContext: Context?): Intent {
            //intent.putExtra(EXTRA_ACCOUNT_ID, currencyId);
            return Intent(packageContext, LoanCalculatorActivity::class.java)
        }
    }
}
