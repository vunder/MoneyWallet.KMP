package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.schedule_skip
import moneywallet.composeapp.generated.resources.schedule_skip_message
import moneywallet.composeapp.generated.resources.schedule_skip_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ScheduleSkipDialog(
    date: String,
    amount: String,
    skipCount: State<Int>,
    onIncSkip: () -> Unit,
    onDecSkip: () -> Unit,
    nextDate: State<String>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.schedule_skip_title)) },
        text = {
            Column {
                val isOpen = remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .clickable(skipCount.value == 1) {
                            isOpen.value = !isOpen.value || skipCount.value > 1
                        }
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = stringResource(
                            Res.string.schedule_skip_message,
                            date,
                            amount
                        )
                    )
                    Icon(
                        if (isOpen.value) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        null
                    )
                }
                AnimatedVisibility(isOpen.value) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onDecSkip) {
                            Icon(Icons.Default.ChevronLeft, null)
                        }
                        Text(skipCount.value.toString())
                        IconButton(onIncSkip) {
                            Icon(Icons.Default.ChevronRight, null)
                        }
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.KeyboardDoubleArrowRight, null)
                        Spacer(Modifier.size(8.dp))
                        Text(nextDate.value)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.schedule_skip))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_no))
            }
        }
    )
}

@Preview
@Composable
private fun PreviewScheduleSkipDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        val counter = remember { mutableStateOf(1) }
        val nextDate = remember { mutableStateOf("") }
        LaunchedEffect(counter.value) {
            nextDate.value = currentLocalDateTime()
                .date
                .plus(counter.value, DateTimeUnit.DAY)
                .toString()
        }
        ScheduleSkipDialog(
            date = "01.02",
            amount = "$123.45",
            skipCount = counter,
            onIncSkip = { counter.value += 1 },
            onDecSkip = { counter.value = (counter.value - 1).coerceAtLeast(1) },
            nextDate = nextDate,
            onDismiss = {},
            onConfirm = {}
        )
    }
}
