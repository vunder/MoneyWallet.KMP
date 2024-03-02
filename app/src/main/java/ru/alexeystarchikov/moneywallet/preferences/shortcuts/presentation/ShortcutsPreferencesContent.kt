package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ShortcutsPreferencesContent() {
    Column(modifier = Modifier.fillMaxWidth()) {

    }
}

@Composable
fun ShortcutListItem() {
    TransactionListItem(item = TransactionUiModel(), onClick = {})
}

@Preview
@Composable
private fun PreviewShortcutListItem() {
    AppTheme {
        ShortcutListItem()
    }
}
