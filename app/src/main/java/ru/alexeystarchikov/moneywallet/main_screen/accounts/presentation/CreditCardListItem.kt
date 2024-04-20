package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import java.math.BigDecimal
import java.util.UUID

@Composable
fun CreditCardListItem(
    item: AccountUiModel.CreditCardAccountUiModel,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .then(modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.image != null) {
            val bitmap = decodeSampledBitmapFromResource(item.image, 100, 100).asImageBitmap()
            Image(
                modifier = Modifier.size(64.dp),
                bitmap = bitmap,
                contentScale = ContentScale.Crop,
                contentDescription = null
            )
        } else {
            Image(
                modifier = Modifier.size(64.dp),
                painter = painterResource(id = item.type.getImageResource()),
                contentScale = ContentScale.Crop,
                contentDescription = null
            )
        }

        Spacer(Modifier.size(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp)
            )
            if (item.creditLimit != AccountBalance.ZERO)
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                    progress = {
                        item.balance.value
                            .subtract(item.creditLimit.value)
                            .divide(item.creditLimit.value)
                            .abs()
                            .toFloat()
                    }
                )
            Row {
                Text(
                    text = stringResource(R.string.account_type_creditcard),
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
            if (item.creditLimit != AccountBalance.ZERO)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(id = R.string.account_debit_card_available),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = item.creditLimit.text,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                    )
                }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(id = R.string.account_balance_caption),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = item.balance.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp)
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewCreditCardListItem() {
    AppTheme {
        CreditCardListItem(
            item = AccountUiModel.CreditCardAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                balance = AccountBalance(BigDecimal(-90), "$10"),
                creditLimit = AccountBalance(BigDecimal(-100), "$115.45")
            ),
            onClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewClosedCreditCardListItem() {
    AppTheme {
        CreditCardListItem(
            item = AccountUiModel.CreditCardAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                balance = AccountBalance.ZERO,
                isOpen = false
            ),
            onClick = {}
        )
    }
}
