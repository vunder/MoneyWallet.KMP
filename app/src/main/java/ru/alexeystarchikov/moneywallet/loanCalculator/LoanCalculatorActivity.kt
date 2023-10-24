package ru.alexeystarchikov.moneywallet.loanCalculator

import android.content.Context
import android.content.Intent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.captionBarPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.ComposableActivityBase
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.loanCalculator.presentation.OptionsContent
import ru.alexeystarchikov.moneywallet.viewModels.LoanCalculatorViewModel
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

    @Composable
    override fun ScreenContent() {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .captionBarPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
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
                priceText
            )
        }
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
