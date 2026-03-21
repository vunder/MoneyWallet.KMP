package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import moneywallet.loancalculator.generated.resources.Res
import moneywallet.loancalculator.generated.resources.loan_calculator_yearly_percent
import org.jetbrains.compose.resources.stringResource

@Composable
fun AnnualRateField(
    modifier: Modifier = Modifier,
    value: String,
    onChange: (String) -> Unit
) {
    TextField(
        modifier = modifier,
        label = {
            Text(
                text = stringResource(Res.string.loan_calculator_yearly_percent),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        value = value,
        onValueChange = onChange,
        keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Decimal),
        singleLine = true
    )
}
