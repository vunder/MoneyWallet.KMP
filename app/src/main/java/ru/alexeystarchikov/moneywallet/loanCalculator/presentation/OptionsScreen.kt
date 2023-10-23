package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import ru.alexeystarchikov.moneywallet.R

@Composable
fun OptionsContent(
    loanAmount: TextFieldValue,
    onLoanAmountTextChange: (TextFieldValue) -> Unit,
    monthsText: String,
    onMonthTextChange: (String) -> Unit,
    percentText: String,
    onPercentTextChange: (String) -> Unit,
    paymentText: String,
    priceText: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.loan_calculator_amount)) },
            value = loanAmount,
            onValueChange = onLoanAmountTextChange,
            keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Decimal)
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            TextField(
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = stringResource(R.string.loan_calculator_months_count),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                value = monthsText,
                onValueChange = onMonthTextChange,
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Decimal)
            )
            TextField(
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = stringResource(R.string.loan_calculator_yearly_percent),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                value = percentText,
                onValueChange = onPercentTextChange,
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Decimal)
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.loan_calculator_monthly_payment))
                Text(text = paymentText)
            }
            Row(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.loan_calculator_loan_price))
                Text(text = priceText)
            }
        }
    }
}
