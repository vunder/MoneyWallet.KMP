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
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.recurring_day_of_week
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DayOfWeekComponent(
    modifier: Modifier = Modifier,
    value: State<Int>,
    onValueChange: (Int) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }

    val firstDayOfWeek = remember { currentPlatform.firstDayOfWeek }
    val items = remember {
        val weekDays = currentPlatform.getWeekNames()
        val w =
            weekDays.filterIndexed { index, _ -> index in (firstDayOfWeek..7) } + weekDays.filterIndexed { index, _ -> index in (1 until firstDayOfWeek) }
        w.mapIndexed { i, s -> i to s }.toMap()
    }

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

//@PreviewLightDark
@Preview
@Composable
private fun PreviewDayOfWeekComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        DayOfWeekComponent(
            value = remember { mutableIntStateOf(0) },
            onValueChange = {}
        )
    }
}