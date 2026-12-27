package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.weekdayName
import ru.alexeystarchikov.moneywallet.helpers.weekdaysFrom
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun BudgetRangeSelector(
    type: BudgetType,
    start: Int,
    end: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var pickerValue1 by remember { mutableIntStateOf(start) }
    var pickerValue2 by remember { mutableIntStateOf(end) }
    // Values to select with their labels, in the display order
    val items = remember(type) {
        when (type) {
            BudgetType.Weekly -> {
                val weekNames = currentPlatform.getWeekNames()
                weekdaysFrom(currentPlatform.firstDayOfWeek).map { it to weekNames.weekdayName(it) }
            }
            // One-time budget uses dates instead of the range, so this selector is not shown for it
            BudgetType.Monthly, BudgetType.OneTime -> (1..31).map { it to it.toString() }
            BudgetType.Yearly -> currentPlatform.getMonthNames().take(12)
                .mapIndexed { index, name -> index + 1 to name }
        }
    }
    fun indexOf(value: Int) = items.indexOfFirst { it.first == value }.coerceAtLeast(0)

    AlertDialog(
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NumberPicker(
                    label = { items[it].second },
                    value = indexOf(pickerValue1),
                    range = items.indices,
                    onValueChange = { pickerValue1 = items[it].first }
                )
                NumberPicker(
                    label = { items[it].second },
                    value = indexOf(pickerValue2),
                    range = items.indices,
                    onValueChange = { pickerValue2 = items[it].first }
                )
            }
        },
        onDismissRequest = onDismiss,
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerValue1, pickerValue2) }) {
                Text(stringResource(Res.string.dialog_ok))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewBudgetRangeSelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BudgetRangeSelector(
            type = BudgetType.Weekly,
            start = 1,
            end = 0,
            onDismiss = {},
            onConfirm = { _, _ -> }
        )
    }
}
