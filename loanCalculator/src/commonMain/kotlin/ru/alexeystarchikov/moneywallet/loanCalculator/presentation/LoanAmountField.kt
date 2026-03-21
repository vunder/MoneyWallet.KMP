package ru.alexeystarchikov.moneywallet.loanCalculator.presentation

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import moneywallet.loancalculator.generated.resources.Res
import moneywallet.loancalculator.generated.resources.loan_calculator_amount
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.loanCalculator.GroupedIntegerTransformation

@Composable
fun LoanAmountField(
    modifier: Modifier = Modifier,
    value: TextFieldValue,
    onChange: (TextFieldValue) -> Unit
) {
    TextField(
        modifier = modifier,
        label = { Text(stringResource(Res.string.loan_calculator_amount)) },
        value = value,
        onValueChange = onChange,
        keyboardOptions = KeyboardOptions.Default.copy(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next
        ),
        singleLine = true,
        visualTransformation = GroupedIntegerTransformation
    )
}
