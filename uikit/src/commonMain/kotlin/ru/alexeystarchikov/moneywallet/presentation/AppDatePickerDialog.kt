package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.datetime.LocalDate
import moneywallet.uikit.generated.resources.Res
import moneywallet.uikit.generated.resources.date_picker_cancel
import moneywallet.uikit.generated.resources.date_picker_ok
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.helpers.fromEpochMilliseconds
import ru.alexeystarchikov.moneywallet.helpers.toEpochMilliseconds

/** Whether a click on a day in [AppDatePickerDialog] applies the date without "OK". */
val LocalApplyDateOnSelection = staticCompositionLocalOf { false }

/** Asks for a date; [onDismiss] hides the dialog and is also called right before [onDateSelected]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    // DatePicker works with UTC midnight milliseconds
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toEpochMilliseconds()
    )
    val apply = { millis: Long ->
        onDismiss()
        onDateSelected(LocalDate.fromEpochMilliseconds(millis))
    }

    val applyOnSelection = LocalApplyDateOnSelection.current

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let(apply) },
                enabled = state.selectedDateMillis != null
            ) {
                Text(stringResource(Res.string.date_picker_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.date_picker_cancel))
            }
        }
    ) {
        DatePicker(state = if (applyOnSelection) ApplyOnSelectionState(state, apply) else state)
    }
}

/**
 * Reports every day the user picks in the calendar, even the already selected one.
 * DatePicker writes [selectedDateMillis] only on user input, so opening the dialog or switching months
 * reports nothing. Typed dates are not reported either: they still need "OK".
 */
@OptIn(ExperimentalMaterial3Api::class)
private class ApplyOnSelectionState(
    private val state: DatePickerState,
    private val onSelected: (Long) -> Unit
) : DatePickerState by state {
    override var selectedDateMillis: Long?
        get() = state.selectedDateMillis
        set(value) {
            state.selectedDateMillis = value
            if (value != null && state.displayMode == DisplayMode.Picker)
                onSelected(value)
        }
}
