package ru.alexeystarchikov.moneywallet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy

/** An entry shown as a dialog over the previous entries (`NavDisplay` needs a [DialogSceneStrategy]). */
inline fun <reified K : NavKey> EntryProviderScope<NavKey>.dialog(
    dialogProperties: DialogProperties = DialogProperties(),
    noinline content: @Composable (K) -> Unit,
) {
    entry<K>(metadata = DialogSceneStrategy.dialog(dialogProperties), content = content)
}
