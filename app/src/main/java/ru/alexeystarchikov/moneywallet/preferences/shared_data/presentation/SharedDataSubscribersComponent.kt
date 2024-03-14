package ru.alexeystarchikov.moneywallet.preferences.shared_data.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SharedDataSubscribersComponent(
    subscribers: List<String>,
    deviceName: String,
    onGetSubscribers: suspend () -> List<String>,
    onItemsChanged: (List<String>) -> Unit
) {
    var subscribersSelector by remember { mutableStateOf(false) }

    if (subscribersSelector) {
        val selected = subscribers.toMutableList()
        AlertDialog(
            title = {},
            text = {
                Box {
                    var allItems by remember { mutableStateOf(emptyList<String>()) }
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(65.dp)
                            .align(Alignment.Center)
                    )
                    LaunchedEffect(key1 = Unit) {
                        allItems = onGetSubscribers() - deviceName
                    }
                    ItemsSelectorContent(
                        items = allItems,
                        selectedItems = subscribers
                    ) { item, checked ->
                        if (checked)
                            selected.add(item)
                        else
                            selected.remove(item)
                    }
                }
            },
            onDismissRequest = { subscribersSelector = false },
            confirmButton = {
                subscribersSelector = false
                onItemsChanged(selected)
            },
            dismissButton = { subscribersSelector = false }
        )
    }

    SettingsClickable(
        name = stringResource(id = R.string.prefs_shared_data_dialog_subscribers),
        description = subscribers.joinToString(", ")
    ) {
        subscribersSelector = true
    }
}

@PreviewLightDark
@Composable
private fun PreviewSharedDataSubscribersComponent() {
    AppTheme {
        SharedDataSubscribersComponent(
            subscribers = listOf(
                "HomePC",
                "Laptop",
                "Tablet",
                "Device 1",
                "Device 2",
                "Device 3",
                "Device 4"
            ),
            deviceName = "",
            onGetSubscribers = { emptyList() },
            onItemsChanged = {}
        )
    }
}
