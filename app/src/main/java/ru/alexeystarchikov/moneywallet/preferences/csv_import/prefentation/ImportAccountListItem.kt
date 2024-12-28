@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.ExperimentalUuidApi

@Composable
fun ImportAccountListItem(
    sourceName: String,
    currencies: ImmutableList<Currency>,
    accounts: ImmutableList<Account>,
    allowSelectAccount: Boolean,
    useExistingAccount: Boolean,
    onUseExistingAccountChange: (Boolean) -> Unit,
    accountType: AccountType,
    onAccountTypeChange: (AccountType) -> Unit,
    accountName: String,
    onAccountNameChange: (String) -> Unit,
    currency: Currency,
    onCurrencyChange: (Currency) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    balanceText: State<String>,
    onBalanceClick: () -> Unit,
    account: Account,
    onAccountChange: (Account) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Text(
            text = sourceName,
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.size(8.dp))

        if (allowSelectAccount)
            Row(
                modifier = Modifier.selectable(
                    selected = useExistingAccount,
                    onClick = { onUseExistingAccountChange(!useExistingAccount) },
                    role = Role.Checkbox
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = useExistingAccount,
                    onCheckedChange = null
                )
                Text(
                    stringResource(id = R.string.prefs_database_import_from_csv_account_settings_use_existing_account),
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

        Spacer(modifier = Modifier.size(8.dp))

        if (!useExistingAccount || !allowSelectAccount) {
            AccountTypeSelector(accountType, onAccountTypeChange)

            Spacer(modifier = Modifier.size(8.dp))

            TextField(
                modifier = Modifier.fillMaxWidth(),
                value = accountName,
                onValueChange = onAccountNameChange,
                label = { Text(stringResource(id = R.string.account_edit_name)) }
            )

            Spacer(modifier = Modifier.size(8.dp))

            CurrencySelector(
                value = currency,
                items = currencies,
                onChange = onCurrencyChange
            )

            Spacer(modifier = Modifier.size(8.dp))

            AmountComponent(
                amountText = balanceText,
                onClick = onBalanceClick,
                titleResId = R.string.account_edit_initial_balance,
            )

            Spacer(modifier = Modifier.size(8.dp))
            TextField(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(id = R.string.account_details_description)) },
                value = description,
                onValueChange = onDescriptionChange,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        } else {
            ExistingAccountSelector(
                value = account,
                items = accounts,
                onChange = onAccountChange
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewNewAccount() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ImportAccountListItem(
            sourceName = "",
            allowSelectAccount = true,
            useExistingAccount = false,
            account = Account(name = "foo"),
            accountName = "",
            accountType = AccountType.Loan,
            currency = Currency.UNKNOWN,
            description = "",
            balanceText = remember { mutableStateOf("$10.12") },
            currencies = emptyList<Currency>().toImmutableList(),
            accounts = emptyList<Account>().toImmutableList(),
            onBalanceClick = {},
            onAccountChange = {},
            onDescriptionChange = {},
            onCurrencyChange = {},
            onAccountTypeChange = {},
            onUseExistingAccountChange = {},
            onAccountNameChange = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewExistingAccount() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ImportAccountListItem(
            sourceName = "",
            allowSelectAccount = true,
            useExistingAccount = true,
            account = Account(name = "foo"),
            accountName = "",
            accountType = AccountType.Loan,
            currency = Currency.UNKNOWN,
            description = "",
            balanceText = remember { mutableStateOf("$0") },
            currencies = emptyList<Currency>().toImmutableList(),
            accounts = emptyList<Account>().toImmutableList(),
            onBalanceClick = {},
            onAccountChange = {},
            onDescriptionChange = {},
            onCurrencyChange = {},
            onAccountTypeChange = {},
            onUseExistingAccountChange = {},
            onAccountNameChange = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewNoExistingAccounts() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ImportAccountListItem(
            sourceName = "1",
            allowSelectAccount = false,
            useExistingAccount = true,
            account = Account(name = "foo"),
            accountName = "2",
            accountType = AccountType.Loan,
            currency = Currency.UNKNOWN,
            description = "",
            balanceText = remember { mutableStateOf("0.12p.") },
            currencies = emptyList<Currency>().toImmutableList(),
            accounts = emptyList<Account>().toImmutableList(),
            onBalanceClick = {},
            onAccountChange = {},
            onDescriptionChange = {},
            onCurrencyChange = {},
            onAccountTypeChange = {},
            onUseExistingAccountChange = {},
            onAccountNameChange = {}
        )
    }
}
