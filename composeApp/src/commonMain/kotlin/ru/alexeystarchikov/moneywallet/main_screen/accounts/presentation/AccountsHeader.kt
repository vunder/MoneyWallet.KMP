package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_group_view_accounts
import moneywallet.composeapp.generated.resources.account_group_view_groups
import moneywallet.composeapp.generated.resources.account_loan_you_owe
import moneywallet.composeapp.generated.resources.accounts_you_have
import moneywallet.composeapp.generated.resources.review_total_balance
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountsSummaryUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors

private val MinWideHeaderWidth = 560.dp
private val WideToggleWidth = 264.dp

/** Totals and the "All accounts / Groups" toggle above the accounts; side by side when there is enough width */
@Composable
fun AccountsHeader(
    summary: AccountsSummaryUiModel?,
    isGroups: Boolean,
    onGroupsChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= MinWideHeaderWidth)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.End),
                verticalAlignment = Alignment.Bottom
            ) {
                if (summary != null) Summary(summary, Modifier.weight(1f))
                ViewToggle(isGroups, onGroupsChange, Modifier.width(WideToggleWidth))
            }
        else
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (summary != null) Summary(summary)
                ViewToggle(isGroups, onGroupsChange)
            }
    }
}

@Composable
private fun Summary(summary: AccountsSummaryUiModel, modifier: Modifier = Modifier) {
    // Long amounts move "You have" and "You owe" under the total
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.Bottom
    ) {
        Column(Modifier.padding(end = 16.dp)) {
            SummaryLabel(stringResource(Res.string.review_total_balance))
            Text(
                text = summary.total.text,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = amountColor(summary.total)
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryAmount(
                label = stringResource(Res.string.accounts_you_have),
                amount = summary.have,
                color = MaterialTheme.colorScheme.onSurface
            )
            SummaryAmount(
                label = stringResource(Res.string.account_loan_you_owe),
                amount = summary.owe,
                color =
                    if (summary.owe.value > BigDecimal.ZERO) customColors.dashboardAmountNegativeColor
                    else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SummaryAmount(label: String, amount: AccountBalance, color: Color) {
    Column(horizontalAlignment = Alignment.End) {
        SummaryLabel(label)
        Text(
            text = amount.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun SummaryLabel(text: String) = Text(
    text = text,
    style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun ViewToggle(isGroups: Boolean, onGroupsChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.padding(3.dp).selectableGroup()) {
            listOf(
                false to Res.string.account_group_view_accounts,
                true to Res.string.account_group_view_groups
            ).forEach { (value, label) ->
                val selected = value == isGroups
                Text(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .selectable(selected = selected, role = Role.RadioButton) { onGroupsChange(value) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    text = stringResource(label),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

internal val previewAccountsSummary = AccountsSummaryUiModel(
    total = AccountBalance(BigDecimal.fromInt(30369), "$30,369.52"),
    have = AccountBalance(BigDecimal.fromInt(30816), "$30,816.70"),
    owe = AccountBalance(BigDecimal.fromInt(447), "$447.18")
)

@Preview
@Composable
private fun PreviewAccountsHeader() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountsHeader(previewAccountsSummary, isGroups = false, onGroupsChange = {})
    }
}
