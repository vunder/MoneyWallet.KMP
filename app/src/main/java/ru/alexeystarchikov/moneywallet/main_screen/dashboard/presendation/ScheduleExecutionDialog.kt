package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.time.LocalDate
import java.util.Date

@Composable
fun ScheduleExecutionDialog(
    data: ScheduleUiModel,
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
                    data.date.dateText,
                    data.amount.text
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
    AppTheme {
        ScheduleExecutionDialog(
            data = ScheduleUiModel.EMPTY.copy(
                date = TransactionDate(null, LocalDate.now(), "01.02", "", Date()),
                amount = Amount.IncomeAmount("$123.45")
            ),
            onDismiss = {},
            onConfirm = {}
        )
    }
}

