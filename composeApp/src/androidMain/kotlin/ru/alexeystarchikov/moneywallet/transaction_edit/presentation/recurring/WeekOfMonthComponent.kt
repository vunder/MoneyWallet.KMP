package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun WeekOfMonthComponent(
    modifier: Modifier = Modifier,
    value: State<Int>,
    onValueChange: (Int) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }
    val localContext = LocalContext.current
    val items = remember {
        localContext.resources.getStringArray(R.array.recurring_week_of_month_names)
            .mapIndexed { index, s -> index to s }
            .toMap()
    }

    Column(modifier = modifier.clickable { dropDownMenu = true }) {
        Text(
            stringResource(id = R.string.recurring_week_of_month),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = items[value.value] ?: "",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp
            )
            Icon(
                Icons.Default.ArrowDropDown,
                null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        DropdownMenu(expanded = dropDownMenu, onDismissRequest = { dropDownMenu = false }) {
            items.forEach {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = it.value,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        dropDownMenu = false
                        onValueChange(it.key)
                    }
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewWeekOfMonthComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        WeekOfMonthComponent(
            value = remember { mutableIntStateOf(4) },
            onValueChange = {}
        )
    }
}