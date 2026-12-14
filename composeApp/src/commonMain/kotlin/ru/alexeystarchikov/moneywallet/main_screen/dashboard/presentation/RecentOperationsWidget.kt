package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_all
import moneywallet.composeapp.generated.resources.dashboard_widget_recent_operations
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardOperationUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.uuid.Uuid
import androidx.compose.ui.tooling.preview.Preview
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

/** Recent operations widget (#80): last operations; transfer = one "A → B" row, received amount when currencies differ. */
@Composable
internal fun RecentOperationsWidget(
    operations: ImmutableList<DashboardOperationUiModel>,
    onClick: (Uuid) -> Unit,
    onAllOperations: () -> Unit
) {
    if (operations.isEmpty()) return
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-recent"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    text = stringResource(Res.string.dashboard_widget_recent_operations),
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(modifier = Modifier.testTag("dashboard-recent-all"), onClick = onAllOperations) {
                    Text(stringResource(Res.string.dashboard_all))
                }
            }
            operations.forEachIndexed { index, op ->
                key(op.id) {
                    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    OperationRow(op, onClick = { onClick(op.id) })
                }
            }
        }
    }
}

@Composable
private fun OperationRow(op: DashboardOperationUiModel, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dashboard-operation-${op.id}")
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f, fill = false)) {
            Text(op.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            op.subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
            Text(
                text = op.amount.text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    op.isTransfer -> customColors.dashboardAmountTransferColor
                    op.amount.isNegative -> customColors.dashboardAmountNegativeColor
                    else -> customColors.dashboardAmountPositiveColor
                },
                maxLines = 1
            )
            op.received?.let {
                Text(
                    modifier = Modifier.testTag("dashboard-operation-received"),
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewOperationRow() {
    AppTheme {
        Column {
            OperationRow(
                op = DashboardOperationUiModel(Uuid.random(), "Groceries", "Today · Debit card", AccountBalance(BigDecimal.fromInt(-1270), "-1 270.50 Kč"), received = null, isTransfer = false),
                onClick = {}
            )
            OperationRow(
                op = DashboardOperationUiModel(Uuid.random(), "Salary", "05.06 · Debit card", AccountBalance(BigDecimal.fromInt(85000), "+85 000 Kč"), received = null, isTransfer = false),
                onClick = {}
            )
            OperationRow(
                op = DashboardOperationUiModel(Uuid.random(), "Debit card → Euro account", "-12.06", AccountBalance(BigDecimal.fromInt(-2500), "-2 500 Kč"), received = "100.00 €", isTransfer = true),
                onClick = {}
            )
            OperationRow(
                op = DashboardOperationUiModel(Uuid.random(), "Debit card → Euro account", "12.06", AccountBalance(BigDecimal.fromInt(2500), "2 500 Kč"), received = "100.00 €", isTransfer = true),
                onClick = {}
            )
        }
    }
}

@Preview
@Composable
private fun PreviewRecentOperationsWidget() {
    AppTheme {
        RecentOperationsWidget(
            operations = persistentListOf(
                DashboardOperationUiModel(Uuid.random(), "Groceries", "Today · Debit card", AccountBalance(BigDecimal.fromInt(-1270), "-1 270.50 Kč"), received = null, isTransfer = false),
                DashboardOperationUiModel(Uuid.random(), "Cafe", "Yesterday · Credit card", AccountBalance(BigDecimal.fromInt(-640), "-640 Kč"), received = null, isTransfer = false),
                DashboardOperationUiModel(Uuid.random(), "Debit card → Euro account", "12.06", AccountBalance(BigDecimal.fromInt(-2500), "-2 500 Kč"), received = "100.00 €", isTransfer = true),
                DashboardOperationUiModel(Uuid.random(), "Salary", "05.06 · Debit card", AccountBalance(BigDecimal.fromInt(85000), "+85 000 Kč"), received = null, isTransfer = false)
            ),
            onClick = {},
            onAllOperations = {}
        )
    }
}
