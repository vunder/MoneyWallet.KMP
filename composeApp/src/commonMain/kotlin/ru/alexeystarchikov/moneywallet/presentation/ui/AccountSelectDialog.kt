package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.presentation.dialogs.AccountSelectDialogContent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableList
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlin.uuid.Uuid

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
                val balance = BigDecimal.fromDouble(10000 + Random.nextDouble() * 10000)
                AccountUiModel.GenericAccountUiModel(
                    id = Uuid.new(),
                    name = "My account ${index + 1}",
                    type = AccountType.Cash,
                    balance = AccountBalance(
                        balance,
                        ((balance.toDouble() * 100).roundToInt() / 100.0).toString()
                    )
                )
            }.toImmutableList(),
            onSelect = {},
            onDismiss = {}
        )
    }
}
