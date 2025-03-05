package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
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
        title = { Text(stringResource(id = R.string.schedule_execute_title)) },
        text = {
            Text(
                stringResource(
                    id = R.string.schedule_execute_message,
                    date,
                    amount
                )
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(id = R.string.schedule_execute))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_no))
            }
        }
    )
}

@PreviewLightDark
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
