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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.BudgetType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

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
    val range = remember(type) {
        when (type) {
            BudgetType.Weekly -> 1..7
            BudgetType.Monthly -> 1..31
            BudgetType.Yearly -> 1..12
        }
    }
    val dfs = remember { DateFormatSymbols.getInstance(Locale.getDefault()) }

    val labels = remember(type) {
        when (type) {
            BudgetType.Weekly -> {
                val dow = Calendar.getInstance(Locale.getDefault()).firstDayOfWeek
                (0..6)
                    .map {
                        val day = if ((dow + it) > Calendar.SATURDAY)
                            Calendar.SUNDAY
                        else
                            dow + it
                        dfs.weekdays[day]
                    }
            }

            BudgetType.Monthly -> (1..31).map { it.toString() }
            BudgetType.Yearly -> dfs.months.toList()
        }
    }

    AlertDialog(
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                NumberPicker(
                    label = { labels[it - 1] },
                    value = pickerValue1,
                    range = range,
                    onValueChange = { pickerValue1 = it }
                )
                NumberPicker(
                    label = { labels[it - 1] },
                    value = pickerValue2,
                    range = range,
                    onValueChange = { pickerValue2 = it }
                )
            }
        },
        onDismissRequest = onDismiss,
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pickerValue1, pickerValue2) }) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}

@PreviewLightDark
@Composable
private fun PreviewBudgetRangeSelector() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        BudgetRangeSelector(
            type = BudgetType.Weekly,
            start = 1,
            end = 7,
            onDismiss = {},
            onConfirm = { _, _ -> }
        )
    }
}
