package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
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
import moneywallet.composeapp.generated.resources.account_balance_caption
import moneywallet.composeapp.generated.resources.account_edit_state_closed
import moneywallet.composeapp.generated.resources.account_type_bankaccount
import moneywallet.composeapp.generated.resources.account_type_cash
import moneywallet.composeapp.generated.resources.account_type_credit
import moneywallet.composeapp.generated.resources.account_type_creditcard
import moneywallet.composeapp.generated.resources.account_type_debitcard
import moneywallet.composeapp.generated.resources.account_type_deposit
import moneywallet.composeapp.generated.resources.account_type_investments
import moneywallet.composeapp.generated.resources.account_type_loan
import moneywallet.composeapp.generated.resources.account_type_other
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.accounts.presentation.getAccountTypeText
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.navigation.sharedNavBounds
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.uuid.Uuid

/** Shared element key of an account name, animated from the accounts list to account details */
data class AccountTitleSharedKey(val accountId: Uuid)

/** Animates the name of the account [accountId] between the accounts list and account details */
@Composable
fun Modifier.sharedAccountTitle(accountId: Uuid): Modifier =
    sharedNavBounds(AccountTitleSharedKey(accountId))

@Composable
fun AccountListItem(
    item: AccountUiModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    nameModifier: Modifier = Modifier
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
                modifier = nameModifier,
                text = item.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp)
            )
            Row {
                Text(
                    text = getAccountTypeText(item.type),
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
                    text = stringResource(Res.string.account_balance_caption),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                )
                Spacer(Modifier.size(8.dp))
                AccountBalanceComponent(item.balance)
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountListItem(
            item = AccountUiModel.GenericAccountUiModel(
                id = Uuid.new(),
                name = "Some account",
                type = AccountType.Loan,
                balance = AccountBalance.ZERO
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewAccountListItemNegativeBalance() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountListItem(
            item = AccountUiModel.GenericAccountUiModel(
                id = Uuid.new(),
                name = "Some account",
                type = AccountType.Loan,
                balance = AccountBalance(BigDecimal.fromDouble(-100.0), "-100")
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewClosedAccountListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        AccountListItem(
            item = AccountUiModel.GenericAccountUiModel(
                id = Uuid.new(),
                name = "Some account",
                type = AccountType.Loan,
                balance = AccountBalance.ZERO,
                isOpen = false
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}
