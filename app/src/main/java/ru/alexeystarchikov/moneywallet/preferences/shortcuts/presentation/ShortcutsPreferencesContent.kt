package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.presentation.ui.TransactionListItem
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ShortcutsPreferencesContent() {
    val viewmodel = hiltViewModel<ShortcutsViewModel>()
    val shortcuts by viewmodel.shortcuts().collectAsState(initial = emptyList())
    LazyColumn(modifier = Modifier.fillMaxWidth()) {
        items(items = shortcuts, key = {it.id}) {
            ShortcutListItem(model = it.transaction)
        }
    }
}

@Composable
fun ShortcutListItem(model: TransactionUiModel) {
    TransactionListItem(item = model, onClick = {})
}

@Preview
@Composable
private fun PreviewShortcutListItem() {
    AppTheme {
        ShortcutListItem(TransactionUiModel())
    }
}
