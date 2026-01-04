package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_link_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutData

@Composable
fun ShortcutsPreferencesScreen(
    modifier: Modifier = Modifier,
    viewModel: ShortcutsViewModel,
    onNavigate: (String?) -> Unit
) {
    val shortcuts by viewModel.shortcuts().collectAsState(initial = emptyList())
    var itemToRemove by remember { mutableStateOf<ShortcutData?>(null) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = {
                onNavigate(null)
            }) {
                Icon(painterResource(Res.drawable.baseline_add_link_24), null)
            }
        }
    ) { innerPaddings ->
        if (itemToRemove != null) {
            RemoveShortcutDialog(
                shortcutName = itemToRemove!!.shortText,
                onDismiss = { itemToRemove = null },
                onSubmit = { viewModel.removeShortcut(itemToRemove!!.id) }
            )
        }

        LazyColumn(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxWidth()
        ) {
            items(items = shortcuts, key = { it.id }) {
                ShortcutListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .animateItem(),
                    shortText = it.shortText,
                    longText = it.longText,
                    model = it.transaction,
                    onClick = { onNavigate(it.id) },
                    onLongClick = { viewModel.pinShortcut(it.id) },
                    onDeleteClick = { itemToRemove = it }
                )
            }
        }
    }
}
