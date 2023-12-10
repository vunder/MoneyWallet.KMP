package ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences

import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ExportToCsvDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { /*TODO*/ }
    )
}

@Preview
@Composable
private fun PreviewExportToCsv() {
    AppTheme {
        ExportToCsvDialog(onDismiss = {})
    }
}
