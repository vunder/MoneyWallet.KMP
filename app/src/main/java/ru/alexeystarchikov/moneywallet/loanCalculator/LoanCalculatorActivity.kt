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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kizitonwose.calendar.core.nextMonth
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.loanCalculator.domain.LoanData
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.ChartContent
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.OptionsContent
import ru.alexeystarchikov.moneywallet.viewModels.LoanCalculatorViewModel
import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.YearMonth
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
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 20 / 255f),
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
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
                            .fillMaxWidth()
                    )

                    ChartSection(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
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
                            .weight(1f)
                    )

                    ChartSection(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(2f)
                    )
                }
        }
    }

    @Composable
    fun OptionsSection(modifier: Modifier = Modifier) {
        var loan by remember {
            mutableStateOf(
                TextFieldValue(
                    if (viewModel.getAmount() > 1e-6)
                        formatter.format(viewModel.getAmount())
                    else
                        ""
                )
            )
        }
        var months by remember {
            mutableStateOf(
                if (viewModel.getMonths() > 0)
                    viewModel.getMonths().toString()
                else
                    ""
            )
        }
        var percent by remember {
            mutableStateOf(
                if (viewModel.getPercent() > 0)
                    viewModel.getPercent().toString()
                else
                    ""
            )
        }

        val currency by viewModel.mainCurrency.collectAsStateWithLifecycle()
        currency.setPreserveDecimals(PreferencesHelper.getPreserveDecimals(LocalContext.current))
        val payment by viewModel.payment.collectAsStateWithLifecycle()
        val price by viewModel.price.collectAsStateWithLifecycle()
        val paymentText = remember(currency, payment) {
            currency.amountToText(payment)
        }
        val priceText = remember(currency, price) {
            currency.amountToText(price)
        }

        OptionsContent(
            loan,
            { field ->
                var formattedString = field.text
                try {
                    val originalString = formattedString.trimValue()
                    val value = originalString.toDouble()
                    formattedString = formatter.format(value)
                } catch (nfe: java.lang.NumberFormatException) {
                    nfe.printStackTrace()
                }

                //setting text after format to EditText
                loan = TextFieldValue(
                    text = formattedString,
                    selection = TextRange(field.selection.start + (formattedString.length - field.text.length))
                )

                if (formattedString.isNotEmpty())
                    try {
                        viewModel.setLoadAmount(formattedString.trimValue().toDouble())
                    } catch (exception: NumberFormatException) {
                        exception.printStackTrace()
                    }
            },
            months,
            { text ->
                months = text
                if (text.isNotEmpty())
                    try {
                        viewModel.setMonths(text.toInt())
                    } catch (exception: NumberFormatException) {
                        exception.printStackTrace()
                    }
            },
            percent,
            { text ->
                percent = text
                if (text.isNotEmpty())
                    try {
                        viewModel.setYearlyPercent(text.toDouble())
                    } catch (exception: NumberFormatException) {
                        exception.printStackTrace()
                    }
            },
            paymentText,
            priceText,
            modifier = modifier
        )
    }

    @Composable
    fun ChartSection(modifier: Modifier = Modifier) {
        val chartData by viewModel.chartData.collectAsStateWithLifecycle()

        ChartContent(
            entries = chartData,
            modifier = modifier
        )
    }

    @Preview
    @Composable
    fun OptionsContentPreview() {
        OptionsContent(
            loanAmount = TextFieldValue("3 200 000"),
            onLoanAmountTextChange = {},
            monthsText = "240",
            onMonthTextChange = {},
            percentText = "5.6",
            onPercentTextChange = {},
            paymentText = "$21 832.05",
            priceText = "$2 039 692.21"
        )
    }

    @Preview
    @Composable
    fun ChartContentPreview() {
        ChartContent(
            entries = persistentListOf(
                LoanData(0, YearMonth.now(), 10.0, 1000.0, 1000.0, 0.0),
                LoanData(1, YearMonth.now().nextMonth, 10.0, 900.0, 1000.0, 50.0),
                LoanData(2, YearMonth.now().nextMonth, 10.0, 800.0, 1000.0, 100.0),
            )
        )
    }

    private fun String.trimValue() = this
        .replace(",".toRegex(), "")
        .replace(" ".toRegex(), "")
        .replace(" ".toRegex(), "")

    companion object {
        fun newIntent(packageContext: Context?): Intent {
            //intent.putExtra(EXTRA_ACCOUNT_ID, currencyId);
            return Intent(packageContext, LoanCalculatorActivity::class.java)
        }
    }
}
