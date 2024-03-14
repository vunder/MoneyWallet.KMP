package ru.alexeystarchikov.moneywallet.preferences.shared_data.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ItemsSelectorContent(
    items: List<String>,
    selectedItems: List<String>,
    onSelectionChange: (String, Boolean) -> Unit
) {
    val state = remember { mutableListOf(*selectedItems.toTypedArray()) }
    LazyColumn {
        items(items = items) { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = state.contains(item), onCheckedChange = {
                    if (it)
                        state.add(item)
                    else
                        state.remove(item)
                    onSelectionChange(item, it)
                })
                Text(
                    text = item,
                    style = MaterialTheme.typography.headlineMedium.copy(color = MaterialTheme.colorScheme.onSurface)
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewItemsSelectorContent() {
    AppTheme {
        ItemsSelectorContent(
            items = (1..5).map { "Device $it" },
            selectedItems = listOf("Device 1", "Device 5", "Device 2"),
            onSelectionChange = { _, _ -> }
        )
    }
}
