package ru.alexeystarchikov.moneywallet.transaction_edit.presentation.recurring

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.recurring_days_of_week
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun DaysOfWeekComponent(
    modifier: Modifier = Modifier,
    value: State<List<Int>>,
    onValueChange: (List<Int>) -> Unit
) {
    var dropDownMenu by remember { mutableStateOf(false) }

    val firstDayOfWeek = remember { currentPlatform.firstDayOfWeek }
    val items = remember {
        val weekDays = currentPlatform.getWeekNames()
        val w =
            weekDays.filterIndexed { index, _ -> index in (firstDayOfWeek..7) } + weekDays.filterIndexed { index, _ -> index in (1 until firstDayOfWeek) }
        w.mapIndexed { i, s -> i to s }.toMap()
    }

    if (dropDownMenu) {
        val list = remember { mutableStateListOf(*value.value.toTypedArray()) }
        AlertDialog(
            text = {
                Column {
                    items.forEach { (index, text) ->
                        val selected = list.contains(index)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selected,
                                    onClick = {
                                        if (selected)
                                            list.remove(index)
                                        else
                                            list.add(index)
                                    },
                                    role = Role.Checkbox
                                )
                                .padding(top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selected,
                                onCheckedChange = null
                            )
                            Text(
                                modifier = Modifier.padding(start = 16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                text = text
                            )
                        }
                    }
                }

            },
            onDismissRequest = { dropDownMenu = false },
            confirmButton = {
                TextButton(onClick = {
                    dropDownMenu = false
                    onValueChange(list.sorted().toList())
                }) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        )
    }

    Column(modifier = modifier.clickable { dropDownMenu = true }) {
        Text(
            stringResource(Res.string.recurring_days_of_week),
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = value.value.map { items[it] }.joinToString(", "),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp
            )
            Icon(
                Icons.Default.ArrowDropDown,
                null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

//@PreviewLightDark
@Preview
@Composable
private fun PreviewDaysOfWeekComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        DaysOfWeekComponent(
            value = remember { mutableStateOf(listOf(1, 4)) },
            onValueChange = {}
        )
    }
}