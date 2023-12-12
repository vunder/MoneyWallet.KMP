package ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ExportDataFormatDialog(
    onDismiss: () -> Unit
) {

}

@Preview
@Composable
private fun PreviewExportDataFormatDialog() {
    AppTheme {
        ExportDataFormatDialog(onDismiss = {})
    }
}