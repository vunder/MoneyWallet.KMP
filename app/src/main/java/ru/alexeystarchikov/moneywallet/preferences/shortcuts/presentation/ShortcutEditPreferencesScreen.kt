package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

@Composable
fun ShortcutEditPreferencesScreen(shortcutId: String?) {
    Text(shortcutId ?: "new one")
}
