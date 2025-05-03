package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.loan_calculator_amount
import moneywallet.composeapp.generated.resources.loan_calculator_loan_price
import moneywallet.composeapp.generated.resources.loan_calculator_monthly_payment
import moneywallet.composeapp.generated.resources.loan_calculator_months_count
import moneywallet.composeapp.generated.resources.loan_calculator_yearly_percent
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun OptionsContent(
    loanAmount: TextFieldValue,
    onLoanAmountTextChange: (TextFieldValue) -> Unit,
    monthsText: String,
    onMonthTextChange: (String) -> Unit,
    percentText: String,
    onPercentTextChange: (String) -> Unit,
    paymentText: String,
    priceText: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        TextField(
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(Res.string.loan_calculator_amount)) },
            value = loanAmount,
            onValueChange = onLoanAmountTextChange,
            keyboardOptions = KeyboardOptions.Default.copy(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            singleLine = true
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            TextField(
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = stringResource(Res.string.loan_calculator_months_count),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                value = monthsText,
                onValueChange = onMonthTextChange,
                keyboardOptions = KeyboardOptions.Default.copy(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                singleLine = true
            )
            TextField(
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = stringResource(Res.string.loan_calculator_yearly_percent),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                value = percentText,
                onValueChange = onPercentTextChange,
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.padding(4.dp))

        if (currentPlatform.isPortrait()) {
            horizontalLoanResults(
                modifier = Modifier.fillMaxWidth(),
                paymentText = paymentText,
                priceText = priceText
            )
        } else {
            verticalLoanResults(
                modifier = Modifier.fillMaxWidth(),
                paymentText = paymentText,
                priceText = priceText
            )
        }
    }
}

@Composable
fun horizontalLoanResults(
    modifier: Modifier = Modifier,
    paymentText: String,
    priceText: String
) {
    Row(modifier = modifier) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                text = stringResource(Res.string.loan_calculator_monthly_payment)
            )
            Text(
                modifier = Modifier.padding(start = 4.dp),
                text = paymentText,
                maxLines = 1
            )
        }
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                text = stringResource(Res.string.loan_calculator_loan_price)
            )
            Text(
                modifier = Modifier.padding(start = 4.dp),
                text = priceText,
                maxLines = 1
            )
        }
    }
}

@Composable
fun verticalLoanResults(
    modifier: Modifier = Modifier,
    paymentText: String,
    priceText: String
) {
    Column(modifier = modifier) {
        Row(
//            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                text = stringResource(Res.string.loan_calculator_monthly_payment)
            )
            Text(
                modifier = Modifier.padding(start = 4.dp),
                text = paymentText,
                maxLines = 1
            )
        }
        Row(
//            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                text = stringResource(Res.string.loan_calculator_loan_price)
            )
            Text(
                modifier = Modifier.padding(start = 4.dp),
                text = priceText,
                maxLines = 1
            )
        }
    }
}

@Preview
@Composable
private fun PreviewOptionsContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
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
}