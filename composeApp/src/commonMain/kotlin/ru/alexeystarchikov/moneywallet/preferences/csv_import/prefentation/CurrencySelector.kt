package ru.alexeystarchikov.moneywallet.preferences.csv_import.prefentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import moneywallet.composeapp.generated.resources.account_edit_currency
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun CurrencySelector(
    value: Currency,
    items: ImmutableList<Currency>,
    onChange: (Currency) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.account_edit_currency),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall
        )
        Row(
            modifier = Modifier
                .clickable { dropDownMenu = true },
            verticalAlignment = Alignment.CenterVertically
        ) {
            CurrencyName(value)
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
                    text = { CurrencyName(it) },
                    onClick = {
                        dropDownMenu = false
                        onChange(it)
                    }
                )
            }
        }
    }
}

@Composable
private fun CurrencyName(currency: Currency) {
    Text(
        text = "${currency.isoCode}, ${currency.suffix}",
        color = MaterialTheme.colorScheme.onSurface
    )
}


@Preview
@Composable
private fun PreviewCurrencySelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        CurrencySelector(Currency.UNKNOWN, persistentListOf(), {})
    }
}
