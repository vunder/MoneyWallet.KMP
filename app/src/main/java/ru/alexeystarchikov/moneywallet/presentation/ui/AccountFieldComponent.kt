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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal

@Composable
fun AccountFieldComponent(
    selectedAccount: AccountWithCurrency,
    accounts: List<AccountWithCurrency>,
    onSelect: (AccountWithCurrency) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = stringResource(id = R.string.AccountText))
            Text(text = selectedAccount.currency.amountToText(selectedAccount.account.balance))
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            var showAccountSelector by remember { mutableStateOf(false) }

            FilledTonalButton(
                onClick = { showAccountSelector = true }
            ) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = selectedAccount.account.name,
                    textAlign = TextAlign.Start
                )
            }

            if (showAccountSelector) {
                AccountSelectDialog(
                    accounts = accounts.filter { it.account.id != selectedAccount.account.id },
                    onSelect = {
                        showAccountSelector = false
                        onSelect(it)
                    },
                    onDismiss = { showAccountSelector = false }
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
            selectedAccount = AccountWithCurrency().apply {
                account = Account(name = "My account", balance = BigDecimal(103.2))
                currency = Currency(suffix = "p.")
            },
            accounts = emptyList(),
            onSelect = {}
        )
    }
}
