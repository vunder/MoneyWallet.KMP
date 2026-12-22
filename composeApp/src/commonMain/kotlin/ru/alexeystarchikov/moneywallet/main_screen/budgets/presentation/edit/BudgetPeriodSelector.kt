package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_period_end
import moneywallet.composeapp.generated.resources.budget_period_start
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.AppDatePickerDialog

private val periodDateFormat = LocalDate.Format {
    day()
    char('.')
    monthNumber()
    char('.')
    year()
}

/** Start and end (inclusive) dates of one-time budget */
@Composable
fun BudgetPeriodSelector(
    start: LocalDate,
    end: LocalDate,
    onStartChanged: (LocalDate) -> Unit,
    onEndChanged: (LocalDate) -> Unit
) {
    Column {
        PeriodDateButton(stringResource(Res.string.budget_period_start), start, onStartChanged)
        Spacer(Modifier.size(8.dp))
        PeriodDateButton(stringResource(Res.string.budget_period_end), end, onEndChanged)
    }
}

@Composable
private fun PeriodDateButton(title: String, date: LocalDate, onChanged: (LocalDate) -> Unit) {
    var isPickerVisible by remember { mutableStateOf(false) }

    Text(text = title, color = MaterialTheme.colorScheme.onSurface)
    ElevatedButton(onClick = { isPickerVisible = true }) {
        Text(
            text = date.format(periodDateFormat),
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (isPickerVisible) {
        AppDatePickerDialog(
            initialDate = date,
            onDateSelected = onChanged,
            onDismiss = { isPickerVisible = false }
        )
    }
}
