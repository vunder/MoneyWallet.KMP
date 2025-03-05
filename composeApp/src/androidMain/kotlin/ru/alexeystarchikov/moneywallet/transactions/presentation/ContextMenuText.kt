package ru.alexeystarchikov.moneywallet.transactions.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ContextMenuText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium
    )
}

@Preview
@Composable
private fun PreviewContextMenuText() {
    AppTheme {
        ContextMenuText("Do something")
    }
}
