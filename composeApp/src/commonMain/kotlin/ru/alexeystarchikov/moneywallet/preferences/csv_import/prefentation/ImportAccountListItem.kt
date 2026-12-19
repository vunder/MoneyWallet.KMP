package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_details_description
import moneywallet.composeapp.generated.resources.account_edit_initial_balance
import moneywallet.composeapp.generated.resources.account_edit_name
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import moneywallet.composeapp.generated.resources.prefs_database_import_from_csv_account_settings_use_existing_account
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerDialog
import ru.alexeystarchikov.moneywallet.presentation.AccountPickerItem
import ru.alexeystarchikov.moneywallet.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.Uuid

@Composable
fun ImportAccountListItem(
    modifier: Modifier = Modifier,
    sourceName: String,
    currencies: ImmutableList<Currency>,
    accounts: ImmutableList<AccountPickerItem>,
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
    onAccountChange: (Uuid) -> Unit
) {
    Column(
        modifier = modifier
    ) {
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = sourceName,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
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
                    stringResource(Res.string.prefs_database_import_from_csv_account_settings_use_existing_account),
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
                label = { Text(stringResource(Res.string.account_edit_name)) }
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
                titleResource = Res.string.account_edit_initial_balance,
            )

            Spacer(modifier = Modifier.size(8.dp))
            TextField(
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(Res.string.account_details_description)) },
                value = description,
                onValueChange = onDescriptionChange,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        } else {
            ExistingAccountField(
                account = account,
                accounts = accounts,
                onChange = onAccountChange
            )
        }
    }
}

@Composable
private fun ExistingAccountField(
    account: Account,
    accounts: ImmutableList<AccountPickerItem>,
    onChange: (Uuid) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.clickable { showPicker = true },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = account.name,
            color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
            painterResource(Res.drawable.baseline_arrow_drop_down_24),
            null,
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
    if (showPicker) {
        AccountPickerDialog(
            accounts = accounts,
            onSelect = {
                showPicker = false
                onChange(it)
            },
            onDismiss = { showPicker = false },
            selectedId = account.id
        )
    }
}

@Preview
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
            currencies = persistentListOf(),
            accounts = persistentListOf(),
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

@Preview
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
            currencies = persistentListOf(),
            accounts = persistentListOf(),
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

@Preview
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
            currencies = persistentListOf(),
            accounts = persistentListOf(),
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
