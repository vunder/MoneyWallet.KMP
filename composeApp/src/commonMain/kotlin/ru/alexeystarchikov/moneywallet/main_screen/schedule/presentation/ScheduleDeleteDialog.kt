package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.schedule_delete_message
import moneywallet.composeapp.generated.resources.schedule_delete_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun ScheduleDeleteDialog(
    date: String,
    amount: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        title = { Text(stringResource(Res.string.schedule_delete_title)) },
        text = { Text(stringResource(Res.string.schedule_delete_message, date, amount)) },
        onDismissRequest = onDismiss,
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_no))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.budget_delete))
            }
        }
    )
}
