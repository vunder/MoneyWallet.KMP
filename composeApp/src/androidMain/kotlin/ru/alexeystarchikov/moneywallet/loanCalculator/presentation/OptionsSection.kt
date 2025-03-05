package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import kotlin.math.max

@Composable
fun OptionsSection(
    modifier: Modifier = Modifier,
    viewModel: LoanCalculatorViewModel,
    formatValue: (Double) -> String
) {
    var loan by remember {
        mutableStateOf(
            TextFieldValue(
                if (viewModel.getAmount() > 1e-6)
                    formatValue(viewModel.getAmount())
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

    val currency by viewModel.mainCurrency.collectAsState()
    val payment by viewModel.payment.collectAsState()
    val price by viewModel.price.collectAsState()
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
                formattedString = formatValue(value)
            } catch (nfe: java.lang.NumberFormatException) {
                nfe.printStackTrace()
            }

            //setting text after format to EditText
            loan = TextFieldValue(
                text = formattedString,
                selection = TextRange(max(0, field.selection.start + (formattedString.length - field.text.length)))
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

private fun String.trimValue() = this
    .replace(",".toRegex(), "")
    .replace(" ".toRegex(), "")
    .replace(" ".toRegex(), "")
