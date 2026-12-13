package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.persistentListOf
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.title_budgets
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetUiModel
import kotlin.uuid.Uuid

@Composable
internal fun BudgetsWidget(budgets: ImmutableList<BudgetUiModel>, onClick: (Uuid) -> Unit) {
    if (budgets.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        WidgetTitle(stringResource(Res.string.title_budgets), "budgets-title")
        budgets.forEach {
            key(it.id) {
                BudgetItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    name = it.name,
                    balance = it.balanceText,
                    percent = it.percent,
                    percentText = it.percentText,
                    onClick = { onClick(it.id) }
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewBudgetsWidget() {
    AppTheme {
        BudgetsWidget(
            budgets = persistentListOf(
                BudgetUiModel(Uuid.random(), "June", "Everyday expenses", 1.38f, "138%", BigDecimal.fromInt(6000), "6 000 Kč", BigDecimal.fromInt(-1632), "-1 632 Kč"),
                BudgetUiModel(Uuid.random(), "June", "Cafe", 0.72f, "72%", BigDecimal.fromInt(2000), "2 000 Kč", BigDecimal.fromInt(560), "560 Kč"),
                BudgetUiModel(Uuid.random(), "June", "Entertainment", 0.15f, "15%", BigDecimal.fromInt(3000), "3 000 Kč", BigDecimal.fromInt(2550), "2 550 Kč")
            ),
            onClick = {}
        )
    }
}
