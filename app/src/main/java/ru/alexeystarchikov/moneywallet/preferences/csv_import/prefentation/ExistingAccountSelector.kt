@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.ExperimentalUuidApi

@Composable
fun ExistingAccountSelector(
    value: Account,
    items: ImmutableList<Account>,
    onChange: (Account) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .clickable { dropDownMenu = true },
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccountName(value)
        Icon(
            Icons.Default.ArrowDropDown,
            null,
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
    DropdownMenu(
        expanded = dropDownMenu,
        onDismissRequest = { dropDownMenu = false }
    ) {
        items.forEach {
            DropdownMenuItem(
                text = { AccountName(it) },
                onClick = {
                    dropDownMenu = false
                    onChange(it)
                }
            )
        }
    }
}

@Composable
private fun AccountName(account: Account) {
    Text(
        text = account.name,
        color = MaterialTheme.colorScheme.onSurface,
//        style = MaterialTheme.typography.headlineSmall
    )
}

@PreviewLightDark
@Composable
private fun PreviewExistingAccountSelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ExistingAccountSelector(
            value = Account(name = "Some account"),
            items = emptyList<Account>().toImmutableList(),
            onChange = {}
        )
    }
}
