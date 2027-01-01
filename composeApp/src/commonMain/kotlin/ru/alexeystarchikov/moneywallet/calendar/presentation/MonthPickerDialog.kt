package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.datetime.YearMonth
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_left_24
import moneywallet.composeapp.generated.resources.baseline_keyboard_arrow_right_24
import moneywallet.composeapp.generated.resources.calendar_choose_month
import moneywallet.composeapp.generated.resources.calendar_next_year
import moneywallet.composeapp.generated.resources.calendar_previous_year
import moneywallet.composeapp.generated.resources.dialog_cancel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform

/** A month between [first] and [last], picked with one click */
@Composable
internal fun MonthPickerDialog(
    selected: YearMonth,
    first: YearMonth,
    last: YearMonth,
    onSelect: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    var year by remember { mutableStateOf(selected.year) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.calendar_choose_month)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(enabled = year > first.year, onClick = { year-- }) {
                        Icon(
                            painterResource(Res.drawable.baseline_keyboard_arrow_left_24),
                            contentDescription = stringResource(Res.string.calendar_previous_year)
                        )
                    }
                    Text(
                        modifier = Modifier.weight(1f),
                        text = year.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    IconButton(enabled = year < last.year, onClick = { year++ }) {
                        Icon(
                            painterResource(Res.drawable.baseline_keyboard_arrow_right_24),
                            contentDescription = stringResource(Res.string.calendar_next_year)
                        )
                    }
                }
                val names = currentPlatform.getShortMonthNames()
                (1..12).chunked(3).forEach { numbers ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        numbers.forEach { number ->
                            val month = YearMonth(year, number)
                            val title = month.title()
                            TextButton(
                                modifier = Modifier.weight(1f).semantics {
                                    contentDescription = title
                                    this.selected = month == selected
                                },
                                enabled = month in first..last,
                                colors =
                                    if (month == selected) ButtonDefaults.buttonColors() else ButtonDefaults.textButtonColors(),
                                onClick = {
                                    onSelect(month)
                                    onDismiss()
                                }
                            ) {
                                Text(names[number - 1], maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.dialog_cancel)) }
        }
    )
}
