package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.tooling.preview.Preview
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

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
            painterResource(Res.drawable.baseline_arrow_drop_down_24),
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

@Preview
@Composable
private fun PreviewExistingAccountSelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ExistingAccountSelector(
            value = Account(name = "Some account"),
            items = persistentListOf(),
            onChange = {}
        )
    }
}
