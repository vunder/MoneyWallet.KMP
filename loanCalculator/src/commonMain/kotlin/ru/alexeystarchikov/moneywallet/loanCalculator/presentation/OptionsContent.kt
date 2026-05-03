package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.loancalculator.generated.resources.Res
import moneywallet.loancalculator.generated.resources.loan_calculator_loan_price
import moneywallet.loancalculator.generated.resources.loan_calculator_monthly_payment
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.util.DeviceConfiguration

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
        LoanAmountField(
            modifier = Modifier.fillMaxWidth(),
            value = loanAmount,
            onChange = onLoanAmountTextChange
        )

        val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
        val deviceConfiguration = DeviceConfiguration.fromWindowSizeClass(windowSizeClass)
        if (deviceConfiguration == DeviceConfiguration.MOBILE_PORTRAIT || deviceConfiguration == DeviceConfiguration.TABLET_PORTRAIT) {
            Row(modifier = Modifier.fillMaxWidth()) {
                MonthsCountField(
                    modifier = Modifier.weight(1f),
                    value = monthsText,
                    onChange = onMonthTextChange
                )
                AnnualRateField(
                    modifier = Modifier.weight(1f),
                    value = percentText,
                    onChange = onPercentTextChange
                )
            }
        } else {
            MonthsCountField(
                modifier = Modifier.fillMaxWidth(),
                value = monthsText,
                onChange = onMonthTextChange
            )
            AnnualRateField(
                modifier = Modifier.fillMaxWidth(),
                value = percentText,
                onChange = onPercentTextChange
            )
        }

        Spacer(modifier = Modifier.padding(4.dp))

        if (deviceConfiguration == DeviceConfiguration.MOBILE_PORTRAIT || deviceConfiguration == DeviceConfiguration.TABLET_PORTRAIT) {
            HorizontalLoanResults(
                modifier = Modifier.fillMaxWidth(),
                paymentText = paymentText,
                priceText = priceText
            )
        } else {
            VerticalLoanResults(
                modifier = Modifier.fillMaxWidth(),
                paymentText = paymentText,
                priceText = priceText
            )
        }
    }
}

@Composable
fun HorizontalLoanResults(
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
fun VerticalLoanResults(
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
