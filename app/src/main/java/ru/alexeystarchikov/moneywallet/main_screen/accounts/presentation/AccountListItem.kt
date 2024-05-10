package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.math.BigDecimal
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountListItem(
    item: AccountUiModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccountImage(item)

        Spacer(Modifier.size(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp)
            )
            Row {
                Text(
                    text = stringResource(
                        id = when (item.type) {
                            AccountType.BankAccount -> R.string.account_type_bankaccount
                            AccountType.Cash -> R.string.account_type_cash
                            AccountType.Credit -> R.string.account_type_credit
                            AccountType.CreditCard -> R.string.account_type_creditcard
                            AccountType.DebitCard -> R.string.account_type_debitcard
                            AccountType.Investments -> R.string.account_type_investments
                            AccountType.Loan -> R.string.account_type_loan
                            AccountType.Deposit -> R.string.account_type_deposit
                            AccountType.Other -> R.string.account_type_other
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                if (!item.isOpen) {
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = stringResource(id = R.string.account_edit_state_closed),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 14.sp,
                            fontStyle = FontStyle.Italic,
                            color = customColors.accountNegativeBalanceColor
                        )
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(id = R.string.account_balance_caption),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = item.balance.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 16.sp,
                        color = if (item.balance.value < BigDecimal.ZERO)
                            customColors.accountNegativeBalanceColor
                        else
                            customColors.accountPositiveBalanceColor
                    )
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewAccountListItem() {
    AppTheme {
        AccountListItem(
            item = AccountUiModel.GenericAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                type = AccountType.Loan,
                balance = AccountBalance.ZERO,
                currencyCode = "USD",
                details = emptyList()
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewAccountListItemNegativeBalance() {
    AppTheme {
        AccountListItem(
            item = AccountUiModel.GenericAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                type = AccountType.Loan,
                balance = AccountBalance(BigDecimal(-100.0), "-100"),
                currencyCode = "USD",
                details = emptyList()
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewClosedAccountListItem() {
    AppTheme {
        AccountListItem(
            item = AccountUiModel.GenericAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                type = AccountType.Loan,
                balance = AccountBalance.ZERO,
                isOpen = false,
                currencyCode = "USD",
                details = emptyList()
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}
