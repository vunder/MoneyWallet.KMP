package ru.alexeystarchikov.moneywallet.accounts.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.accounts.domain.ProjectionModel
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal
import java.util.Date

@Composable
fun ProjectionItem(
    modifier: Modifier = Modifier,
    item: ProjectionModel.ProjectionData
) {
    Text(text = item.amount.toString())
}

@Preview
@Composable
private fun PreviewProjectionItem() {
    AppTheme {
        ProjectionItem(
            item = ProjectionModel.ProjectionData(
                date = Date(),
                amount = BigDecimal.ZERO,
                currency = Currency.UNKNOWN,
                account = "My Cash",
                project = null,
                category = null,
                receiver = null,
                otherAccount = null,
                memo = "???"
            )
        )
    }
}
