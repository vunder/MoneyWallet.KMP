package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.category_type_expense_short
import moneywallet.composeapp.generated.resources.category_type_income_short
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

@Composable
fun CategoryItem(
    modifier: Modifier,
    name: String,
    isIncome: Boolean,
    emphasize: Boolean,
    onClick: () -> Unit
) {
    Row(modifier = modifier
        .clickable { onClick() }
        .padding(vertical = 12.dp)) {
        val fontSize = MaterialTheme.typography.bodyMedium.fontSize
        Text(
            modifier = Modifier.weight(1f),
            text = name,
            maxLines = 1,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
                fontSize = if (emphasize) fontSize * 1.2 else fontSize
            )
        )
        Text(
            text = stringResource(if (isIncome) Res.string.category_type_income_short else Res.string.category_type_expense_short),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = if (isIncome) customColors.amountPositiveColor else customColors.amountNegativeColor,
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
                fontSize = if (emphasize) fontSize * 1.2 else fontSize
            )
        )
    }
}

@Preview
@Composable
private fun PreviewIncomeCategory() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        CategoryItem(
            modifier = Modifier,
            name = "Salary",
            isIncome = true,
            emphasize = false,
            onClick = {})
    }
}

@Preview
@Composable
private fun PreviewExpenseCategory() {
    AppTheme {
        CategoryItem(
            modifier = Modifier,
            name = "     Mobile phone",
            isIncome = false,
            emphasize = false,
            onClick = {})
    }
}

@Preview
@Composable
private fun PreviewTopIncomeCategory() {
    AppTheme {
        CategoryItem(
            modifier = Modifier,
            name = "Salary",
            isIncome = true,
            emphasize = true,
            onClick = {})
    }
}

@Preview
@Composable
private fun PreviewTopExpenseCategory() {
    AppTheme {
        CategoryItem(
            modifier = Modifier,
            name = "     Mobile phone",
            isIncome = false,
            emphasize = true,
            onClick = {})
    }
}
