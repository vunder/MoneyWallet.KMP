package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSelectDialog(
    accounts: ImmutableList<AccountUiModel>,
    onSelect: (AccountUiModel) -> Unit,
    onDismiss: () -> Unit
) {
    BasicAlertDialog(onDismissRequest = onDismiss) {
        AccountSelectDialogContent(
            accounts = accounts,
            onAccountSelected = onSelect
        )
    }
}

@Preview
@Composable
private fun PreviewAccountSelectDialog() {
    AppTheme {
        AccountSelectDialog(
            accounts = List(150) { index ->
                val balance = BigDecimal(10000 + Math.random() * 10000)
                AccountUiModel.GenericAccountUiModel(
                    id = UUID.randomUUID(),
                    name = "My account ${index + 1}",
                    type = AccountType.Cash,
                    balance = AccountBalance(balance, ((balance.toFloat() * 100).roundToInt() / 100.0).toString()),
                    currencyCode = "USD",
                    details = emptyList()
                )
            }.toImmutableList(),
            onSelect = {},
            onDismiss = {}
        )
    }
}
