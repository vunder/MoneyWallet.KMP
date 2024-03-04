package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.hilt.navigation.compose.hiltViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.application.ShortcutsViewModel
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutData
import java.util.UUID

@Composable
fun ShortcutsPreferencesContent(onNavigate: (String?) -> Unit) {
    val viewmodel = hiltViewModel<ShortcutsViewModel>()
    val shortcuts by viewmodel.shortcuts().collectAsState(initial = emptyList())
    var itemToRemove by remember { mutableStateOf<ShortcutData?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                onNavigate(null)
            }) {
                Icon(Icons.Default.Add, null)
            }
        }
    ) { innerPaddings ->
        if (itemToRemove != null) {
            RemoveShortcutDialog(
                shortcutName = itemToRemove!!.shortText,
                onDismiss = { itemToRemove = null },
                onSubmit = { viewmodel.removeShortcut(itemToRemove!!.id) }
            )
        }

        LazyColumn(
            modifier = Modifier
                .padding(innerPaddings)
                .fillMaxWidth()
        ) {
            items(items = shortcuts, key = { it.id }) {
                ShortcutListItem(
                    shortText = it.shortText,
                    longText = it.longText,
                    model = it.transaction,
                    onClick = {
                        onNavigate(it.id)
//                        val data = viewmodel.getData(it.id)
//                        if (data != null) {
//                            val intent = Intent(localContext, ShortcutEditActivity::class.java)
//                            ShortcutsHelper.setData(intent, data.transaction, data.tags)
//                            ShortcutsHelper.setId(intent, it.id)
//                            ShortcutsHelper.setShortTitle(intent, it.shortText)
//                            ShortcutsHelper.setLongTitle(intent, it.longText)
//                            localContext.startActivity(intent)
//                        }
                    },
                    onLongClick = { viewmodel.pinShortcut(it.id) },
                    onDeleteClick = { itemToRemove = it }
                )
            }
        }
    }
}
