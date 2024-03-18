package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ImportAccountListItem() {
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

//        ExistingAccountSelector()
    }
}

@PreviewLightDark
@Composable
private fun PreviewImportAccountListItem() {
    AppTheme {
        ImportAccountListItem()
    }
}
