package ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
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
fun LoanListItem(
    item: AccountUiModel.LoanAccountUiModel,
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
            Row {
                Text(
                    text = stringResource(R.string.account_type_loan),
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
                    text = stringResource(
                        id = when {
                            item.balance.value > BigDecimal.ZERO -> R.string.account_loan_owes_you
                            item.balance.value < BigDecimal.ZERO -> R.string.account_loan_you_owe
                            else -> R.string.dialog_ok
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                )
                if (item.balance.value != BigDecimal.ZERO) {
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = item.balance.text,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp)
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewLoanListItem() {
    AppTheme {
        LoanListItem(
            item = AccountUiModel.LoanAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                balance = AccountBalance.ZERO
            ),
            onClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewLoanYouOweListItem() {
    AppTheme {
        LoanListItem(
            item = AccountUiModel.LoanAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                balance = AccountBalance(BigDecimal(-10), "$10")
            ),
            onClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewLoanOwesYouListItem() {
    AppTheme {
        LoanListItem(
            item = AccountUiModel.LoanAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                balance = AccountBalance(BigDecimal(10), "$10")
            ),
            onClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewClosedLoanListItem() {
    AppTheme {
        LoanListItem(
            item = AccountUiModel.LoanAccountUiModel(
                id = UUID.randomUUID(),
                name = "Some account",
                balance = AccountBalance.ZERO,
                isOpen = false
            ),
            onClick = {}
        )
    }
}
