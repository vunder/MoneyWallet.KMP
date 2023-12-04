package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ShortcutsPreferencesContent() {
    Column(modifier = Modifier.fillMaxWidth()) {

    }
}

@Preview
@Composable
private fun PreviewShortcutsPreferencesContent() {
    AppTheme {
        ShortcutsPreferencesContent()
    }
}
