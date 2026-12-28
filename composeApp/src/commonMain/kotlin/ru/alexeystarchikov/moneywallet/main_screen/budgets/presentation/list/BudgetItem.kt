package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.BudgetRow
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@Composable
fun BudgetItem(
    budget: BudgetUiModel,
    today: LocalDate,
    format: (BigDecimal) -> String,
    showTodayLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BudgetCard(modifier) {
        BudgetRow(
            budget = budget,
            today = today,
            format = format,
            modifier = Modifier
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            showPeriod = true,
            showTodayLabel = showTodayLabel
        )
    }
}

@Composable
internal fun BudgetCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) { content() }
}

@Preview
@Composable
fun PreviewBudgetItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BudgetItem(
            budget = BudgetUiModel.Empty.copy(
                id = Uuid.new(),
                period = "01.11 - 30.11",
                name = "Fun",
                percent = 0.48f,
                limit = BigDecimal.fromInt(1000),
                balance = BigDecimal.fromInt(-480),
                periodStart = LocalDateTime(2026, 11, 1, 0, 0),
                periodEnd = LocalDateTime(2026, 12, 1, 0, 0)
            ),
            today = LocalDate(2026, 11, 19),
            format = { "$${it.toPlainString()}" },
            showTodayLabel = true,
            onClick = {},
            onLongClick = {}
        )
    }
}
