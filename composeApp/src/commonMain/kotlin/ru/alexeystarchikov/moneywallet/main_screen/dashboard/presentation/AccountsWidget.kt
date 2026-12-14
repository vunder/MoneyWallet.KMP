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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dashboard_all_count
import moneywallet.composeapp.generated.resources.title_accounts
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardAccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardAccountsUiState
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.uuid.Uuid
import ru.alexeystarchikov.moneywallet.persistentListOf

/** Accounts widget (#79): open accounts with balances; excluded-from-balance accounts muted. */
@Composable
internal fun AccountsWidget(
    accounts: DashboardAccountsUiState,
    onAccountClick: (Uuid) -> Unit,
    onAllAccounts: () -> Unit
) {
    if (accounts.items.isEmpty()) return
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard-accounts"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.title_accounts),
                    style = MaterialTheme.typography.titleMedium
                )
                if (accounts.hasMore) {
                    TextButton(
                        modifier = Modifier.testTag("dashboard-accounts-all"),
                        onClick = onAllAccounts
                    ) {
                        Text(stringResource(Res.string.dashboard_all_count, accounts.openCount))
                    }
                }
            }
            accounts.items.forEachIndexed { index, account ->
                key(account.id) {
                    if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    AccountRow(account = account, onClick = { onAccountClick(account.id) })
                }
            }
        }
    }
}

@Composable
private fun AccountRow(account: DashboardAccountUiModel, onClick: () -> Unit) {
    val alpha = if (account.muted) .5f else 1f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("dashboard-account-${account.id}")
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(alpha),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = account.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            modifier = Modifier.padding(start = 12.dp),
            text = account.balance.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color =
                if (account.balance.isNegative)
                    customColors.dashboardAmountNegativeColor
                else
                    MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Preview
@Composable
private fun PreviewAccountRow() {
    AppTheme {
        AccountRow(
            account = DashboardAccountUiModel(
                id = Uuid.random(),
                name = "Debit card",
                balance = AccountBalance(BigDecimal.fromInt(186210), "186 210 Kč"),
                muted = false
            ),
            onClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewAccountsWidget() {
    AppTheme {
        AccountsWidget(
            accounts = DashboardAccountsUiState(
                items = persistentListOf(
                    DashboardAccountUiModel(
                        Uuid.random(),
                        "Cash",
                        AccountBalance(BigDecimal.fromInt(12400), "12 400 Kč"),
                        muted = false
                    ),
                    DashboardAccountUiModel(
                        Uuid.random(),
                        "Debit card",
                        AccountBalance(BigDecimal.fromInt(186210), "186 210 Kč"),
                        muted = false
                    ),
                    DashboardAccountUiModel(
                        Uuid.random(),
                        "Savings",
                        AccountBalance(BigDecimal.fromInt(80000), "80 000 Kč"),
                        muted = true
                    ),
                    DashboardAccountUiModel(
                        Uuid.random(),
                        "Credit card",
                        AccountBalance(BigDecimal.fromInt(-28116), "-28 116 Kč"),
                        muted = false
                    ),
                    DashboardAccountUiModel(
                        Uuid.random(),
                        "Euro account",
                        AccountBalance(BigDecimal.fromInt(1250), "1 250.00 €"),
                        muted = false
                    )
                ),
                openCount = 12
            ),
            onAccountClick = {},
            onAllAccounts = {}
        )
    }
}
