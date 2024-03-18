package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dataImport.ImportAccountInfo
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.math.BigDecimal
import java.util.Date

@Composable
fun ImportAccountListItem(item: ImportAccountInfo) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Account"
        )
        Row(
            modifier = Modifier.selectable(
                selected = false,
                onClick = {},
                role = Role.Checkbox
            )
        ) {
            Text(stringResource(id = R.string.prefs_database_import_from_csv_account_settings_use_existing_account))
            Checkbox(checked = false, onCheckedChange = {})
        }

        AccountTypeSelector(AccountType.Other, {})

        TextField(
            value = "",
            onValueChange = {},
            label = { Text(stringResource(id = R.string.account_edit_name)) }
        )

        CurrencySelector(
            value = Currency.UNKNOWN,
            items = emptyList<Currency>().toImmutableList()
        ) {}

        AmountComponent(
            amountText = "0",
            onClick = {},
            title = R.string.account_edit_initial_balance
        )

        TextField(
            label = { Text(stringResource(id = R.string.account_details_description)) },
            value = "",
            onValueChange = {},
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )

        if (item.useExistingAccount && item.allowSelectExistingAccount)
            ExistingAccountSelector(
                value = item.existingAccount,
                items = emptyList<Account>().toImmutableList(),
                onChange = { item.existingAccount = it }
            )
    }
}

@PreviewLightDark
@Composable
private fun PreviewImportAccountListItem() {
    AppTheme {
        ImportAccountListItem(
            ImportAccountInfo(
                sourceName = "",
                allowSelectExistingAccount = true,
                canUseExistingAccount = true,
                useExistingAccount = false,
                existingAccount = Account(name = "foo"),
                name = "",
                type = AccountType.Loan,
                currency = Currency.UNKNOWN,
                description = "",
                isOpen = true,
                startBalance = BigDecimal.TEN,
                startBalanceDate = Date()
            )
        )
    }
}
