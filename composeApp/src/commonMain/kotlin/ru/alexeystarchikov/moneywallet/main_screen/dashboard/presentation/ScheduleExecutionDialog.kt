package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.schedule_execute
import moneywallet.composeapp.generated.resources.schedule_execute_message
import moneywallet.composeapp.generated.resources.schedule_execute_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ScheduleExecutionDialog(
    date: String,
    amount: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.schedule_execute_title)) },
        text = {
            Text(
                stringResource(
                    Res.string.schedule_execute_message,
                    date,
                    amount
                )
            )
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
