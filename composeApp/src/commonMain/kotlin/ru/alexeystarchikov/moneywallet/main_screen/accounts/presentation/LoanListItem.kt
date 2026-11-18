package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_edit_state_closed
import moneywallet.composeapp.generated.resources.account_loan_owes_you
import moneywallet.composeapp.generated.resources.account_loan_you_owe
import moneywallet.composeapp.generated.resources.account_type_loan
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.uuid.Uuid

@Composable
fun LoanListItem(
    item: AccountUiModel.LoanAccountUiModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    sharedModifiers: AccountSharedModifiers = AccountSharedModifiers.None
) {
    Row(
        modifier = Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccountImage(item, modifier = sharedModifiers.icon)

        Spacer(Modifier.size(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                modifier = sharedModifiers.name,
                text = item.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp)
            )
            Row {
                Text(
                    text = stringResource(Res.string.account_type_loan),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                if (!item.isOpen) {
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = stringResource(Res.string.account_edit_state_closed),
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
                    text = stringResource(
                        when (item.owe) {
                            true -> Res.string.account_loan_owes_you
                            false -> Res.string.account_loan_you_owe
                            else -> Res.string.dialog_ok
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                )
                if (item.owe != null) {
                    Spacer(Modifier.size(8.dp))
                    AccountBalanceComponent(item.balance, sharedModifiers.balance)
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewLoanListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        LoanListItem(
            item = AccountUiModel.LoanAccountUiModel(
                id = Uuid.new(),
                name = "Some account",
                balance = AccountBalance.ZERO
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewLoanYouOweListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        LoanListItem(
            item = AccountUiModel.LoanAccountUiModel(
                id = Uuid.new(),
                name = "Some account",
                balance = AccountBalance(BigDecimal.fromInt(10), "$10"),
                owe = false
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewLoanOwesYouListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        LoanListItem(
            item = AccountUiModel.LoanAccountUiModel(
                id = Uuid.new(),
                name = "Some account",
                balance = AccountBalance(BigDecimal.fromInt(10), "$10"),
                owe = true
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewClosedLoanListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        LoanListItem(
            item = AccountUiModel.LoanAccountUiModel(
                id = Uuid.new(),
                name = "Some account",
                balance = AccountBalance.ZERO,
                isOpen = false
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}
