package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.schedule_execute
import moneywallet.composeapp.generated.resources.schedule_execute_message
import moneywallet.composeapp.generated.resources.schedule_execute_title
import moneywallet.composeapp.generated.resources.schedule_last_occurrence_warning
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ScheduleExecutionDialog(
    date: String,
    amount: String,
    isLastOccurrence: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.schedule_execute_title)) },
        text = {
            Column {
                Text(
                    stringResource(
                        Res.string.schedule_execute_message,
                        date,
                        amount
                    )
                )
                if (isLastOccurrence) {
                    Text(
                        stringResource(Res.string.schedule_last_occurrence_warning),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.schedule_execute))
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
private fun PreviewScheduleExecutionDialog() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ScheduleExecutionDialog(
            date = "01.02",
            amount = "$123.45",
            onDismiss = {},
            onConfirm = {}
        )
    }
}
