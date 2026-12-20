package ru.alexeystarchikov.moneywallet.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import moneywallet.composeapp.generated.resources.AccountText
import moneywallet.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountBalance
import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.AccountUiModel
import ru.alexeystarchikov.moneywallet.main_screen.accounts.presentation.toAccountPickerItems
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerDialog
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@Composable
fun AccountFieldComponent(
    selectedAccount: AccountUiModel,
    accounts: ImmutableList<AccountUiModel>,
    onSelect: (AccountUiModel) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = stringResource(Res.string.AccountText))
            Text(text = selectedAccount.balance.text)
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            var showAccountSelector by remember { mutableStateOf(false) }

            FilledTonalButton(
                onClick = { showAccountSelector = true }
            ) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = selectedAccount.name,
                    textAlign = TextAlign.Start
                )
            }

            if (showAccountSelector) {
                AccountPickerDialog(
                    accounts = remember(accounts) { accounts.toAccountPickerItems() },
                    onSelect = { id ->
                        showAccountSelector = false
                        accounts.firstOrNull { it.id == id }?.let(onSelect)
                    },
                    onDismiss = { showAccountSelector = false },
                    selectedId = selectedAccount.id
                )
            }
        }
    }
}

@Preview
@Composable
private fun PreviewAccountSelectComponent() {
    AppTheme {
        AccountFieldComponent(
            selectedAccount = AccountUiModel.GenericAccountUiModel(
                id = Uuid.new(),
                name = "My account",
                type = AccountType.Cash,
                balance = AccountBalance(BigDecimal.fromDouble(103.2), "$103.2")
            ),
            accounts = persistentListOf(),
            onSelect = {}
        )
    }
}
