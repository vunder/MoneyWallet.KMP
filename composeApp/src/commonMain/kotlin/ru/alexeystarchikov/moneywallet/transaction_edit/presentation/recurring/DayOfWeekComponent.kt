package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_arrow_drop_down_24
import moneywallet.composeapp.generated.resources.recurring_day_of_week
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DayOfWeekComponent(
    modifier: Modifier = Modifier,
    firstDayOfWeek: Int,
    weekDays: ImmutableList<String>,
    value: State<Int>,
    onValueChange: (Int) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }

    // weekDays are always from Monday to Sunday
    // Required mapping ISO day of week (Sun - Sat) to week day names
    val items = remember { weekDays.weekDaysToIsoNumber(firstDayOfWeek) }

    Column(modifier = modifier.clickable { dropDownMenu = true }) {
        Text(
            stringResource(Res.string.recurring_day_of_week),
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
                painterResource(Res.drawable.baseline_arrow_drop_down_24),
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

@Preview
@Composable
private fun PreviewDayOfWeekComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        DayOfWeekComponent(
            firstDayOfWeek = 1,
            weekDays = persistentListOf("пн", "вт", "ср", "чт", "пт", "сб", "вс"),
            value = remember { mutableIntStateOf(2) },
            onValueChange = {}
        )
    }
}
