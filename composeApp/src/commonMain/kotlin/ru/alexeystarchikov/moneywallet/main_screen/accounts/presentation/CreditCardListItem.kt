package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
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
import moneywallet.composeapp.generated.resources.account_debit_card_available
import moneywallet.composeapp.generated.resources.account_edit_state_closed
import moneywallet.composeapp.generated.resources.account_type_creditcard
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import kotlin.uuid.Uuid

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CreditCardListItem(
    item: AccountUiModel.CreditCardAccountUiModel,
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
            item.creditUsage?.let {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                    progress = { it }
                )
            }
            Row {
                Text(
                    text = stringResource(Res.string.account_type_creditcard),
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
            if (item.available != AccountBalance.ZERO)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.account_debit_card_available),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = item.available.text,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            color = if (item.available.value < BigDecimal.ZERO && item.available.value.abs().toDouble() > 1e-6)
                                customColors.accountNegativeBalanceColor
                            else
                                customColors.accountPositiveBalanceColor
                        )
                    )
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
private fun PreviewCreditCardListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        CreditCardListItem(
            item = AccountUiModel.CreditCardAccountUiModel(
                id = Uuid.new(),
                name = "Some account",
                balance = AccountBalance(BigDecimal.fromInt(-90), "$-90"),
                available = AccountBalance(BigDecimal.fromInt(10), "$10"),
                creditUsage = .9f
            ),
            onClick = {},
            onLongClick = {}
        )
    }
}

@Preview
@Composable
private fun PreviewClosedCreditCardListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        CreditCardListItem(
            item = AccountUiModel.CreditCardAccountUiModel(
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
