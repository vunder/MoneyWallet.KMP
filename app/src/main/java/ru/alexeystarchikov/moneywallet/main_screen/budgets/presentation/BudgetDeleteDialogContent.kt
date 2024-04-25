package ru.alexeystarchikov.moneywallet.main_screen.budgets.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun BudgetDeleteDialogContent(
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(modifier = Modifier
        .background(MaterialTheme.colorScheme.surface)
        .padding(16.dp)) {
        Text(
            text = stringResource(id = R.string.budget_delete_title),
            style = MaterialTheme.typography.displaySmall.copy(color = MaterialTheme.colorScheme.onSurface)
        )
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = stringResource(id = R.string.budget_delete_message, name),
            style = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)
        )

        Spacer(modifier = Modifier.size(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_cancel))
            }
            Spacer(modifier = Modifier.size(32.dp))
            TextButton(onClick = onConfirm) {
                Text(stringResource(id = R.string.budget_delete_button_yes))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewBudgetDeleteDialogContent() {
    AppTheme {
        BudgetDeleteDialogContent(name = "Some test budget", onConfirm = {}, onDismiss = {})
    }
}
