package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.details

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.AmountLeft
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.AmountSpend
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetInfoModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.util.Locale

@Composable
fun BudgetInfo(
    info: State<BudgetInfoModel>,
    onPrevPeriod: () -> Unit,
    canGoForward: State<Boolean>,
    onNextPeriod: () -> Unit
) {
    val infoValue = info.value
    Column(
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevPeriod) {
                Icon(Icons.Default.ChevronLeft, null)
            }
            Text(
                modifier = Modifier.weight(1f),
                text = if (infoValue.periodEnd != null)
                    stringResource(
                        id = R.string.budget_details_period,
                        infoValue.periodStart,
                        infoValue.periodEnd
                    )
                else
                    infoValue.periodStart,
                style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                textAlign = TextAlign.Center
            )
            IconButton(onClick = onNextPeriod, enabled = canGoForward.value) {
                Icon(Icons.Default.ChevronRight, null)
            }
        }

        NameValueRow(stringResource(id = R.string.budget_limit), infoValue.limit)

        NameValueRow(
            name = when (infoValue.spendStatus) {
                AmountSpend.Spend -> stringResource(R.string.budget_details_spend)
                AmountSpend.Earned -> stringResource(R.string.budget_details_earned)
                else -> "?"
            },
            value = infoValue.spend
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            ValueText(
                text = String.format(Locale.getDefault(), "%.2f%%", infoValue.spendPart * 100),
            )
        }

        NameValueRow(
            when (infoValue.leftStatus) {
                AmountLeft.SpendOverdraft -> stringResource(R.string.budget_details_spend_overdraft)
                AmountLeft.Left -> stringResource(R.string.budget_details_left)
                AmountLeft.OverEarned -> stringResource(R.string.budget_details_over_earned)
                AmountLeft.NotEarned -> stringResource(R.string.budget_details_not_earned)
                else -> "?"
            },
            infoValue.left
        )

        LinearProgressIndicator(
            progress = { infoValue.spendPart },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewBudgetInfo() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BudgetInfo(
            info = remember {
                mutableStateOf(
                    BudgetInfoModel(
                        name = "Some budget",
                        periodStart = "May 2023",
                        periodEnd = "July 2023",
                        limit = "$100,000",
                        spendStatus = AmountSpend.Spend,
                        spend = "$89,211.12",
                        spendPart = .8912f,
                        leftStatus = AmountLeft.NotEarned,
                        left = "$23,123.45"
                    )
                )
            },
            onPrevPeriod = {},
            canGoForward = remember { mutableStateOf(false) },
            onNextPeriod = {}
        )
    }
}
