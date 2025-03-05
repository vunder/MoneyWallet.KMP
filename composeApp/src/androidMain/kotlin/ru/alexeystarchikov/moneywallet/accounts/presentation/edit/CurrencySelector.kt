@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.domain.CurrencyUiModel
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Composable
fun CurrencySelector(
    modifier: Modifier = Modifier,
    value: CurrencyUiModel,
    items: ImmutableList<CurrencyUiModel>,
    onChanged: (CurrencyUiModel) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }
    Column(modifier = modifier.clickable { dropDownMenu = true }) {
        Text(
            text = stringResource(id = R.string.account_edit_currency),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            CurrencyName(modifier = Modifier.weight(1f), currency = value)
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
                    text = { CurrencyName(currency = it) },
                    onClick = {
                        dropDownMenu = false
                        onChanged(it)
                    }
                )
            }
        }
    }
}

@Composable
private fun CurrencyName(modifier: Modifier = Modifier, currency: CurrencyUiModel) {
    Text(
        modifier = modifier,
        text = "${currency.code}, ${currency.suffix}",
        color = MaterialTheme.colorScheme.onSurface
    )
}


@PreviewLightDark
@Composable
private fun PreviewCurrencySelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        CurrencySelector(
            value = CurrencyUiModel(Uuid.new(), "US Dollar", "USD", "$", 2),
            items = persistentListOf(),
            onChanged = {}
        )
    }
}
