package ru.alexeystarchikov.moneywallet.preferences.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SettingsSelector(
    icon: @Composable (RowScope.() -> Unit)? = null,
    name: String,
    state: State<T>,
    items: PersistentMap<T, String>,
    onSave: (T) -> Unit
) {
    // if the dialog is visible
    var isDialogShown by remember { mutableStateOf(false) }

    // conditional visibility in dependence to state
    if (isDialogShown) {
        AlertDialog(onDismissRequest = {
            // dismiss the dialog on touch outside
            isDialogShown = false
        }) {
            SelectDialog(name, state, items) {
                // to dismiss dialog from within
                isDialogShown = false
                onSave(it)
            }
        }
    }

    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = { isDialogShown = true }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon?.let {
                    it()
                    Spacer(modifier = Modifier.width(32.dp))
                }
                Column {
                    NameItem(text = name)
                    // Current value
                    ValueItem(text = items[state.value] ?: "")
                }
            }
//            Spacer(modifier = Modifier.weight(1.0f))
//            Switch(
//                checked = state.value,
//                onCheckedChange = { onClick() }
//            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSelector(
    icon: @Composable (RowScope.() -> Unit)? = null,
    name: String,
    state: State<String>,
    items: PersistentList<String>,
    onSave: (String) -> Unit
) {
    // if the dialog is visible
    var isDialogShown by remember { mutableStateOf(false) }

    // conditional visibility in dependence to state
    if (isDialogShown) {
        AlertDialog(onDismissRequest = {
            // dismiss the dialog on touch outside
            isDialogShown = false
        }) {
            SelectDialog(name, state, items) {
                // to dismiss dialog from within
                isDialogShown = false
                onSave(it)
            }
        }
    }

    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        onClick = { isDialogShown = true }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon?.let {
                    it()
                    Spacer(modifier = Modifier.width(32.dp))
                }
                Column {
                    NameItem(text = name)
                    // Current value
                    ValueItem(text = state.value)
                }
            }
//            Spacer(modifier = Modifier.weight(1.0f))
//            Switch(
//                checked = state.value,
//                onCheckedChange = { onClick() }
//            )
        }
    }
}

@Composable
private fun<T> SelectDialog(
    name: String,
    storedValue: State<T>,
    items: PersistentMap<T, String>,
    onSelect: (T) -> Unit
) {
    // storage for new input
    var selectedItemState by remember { mutableStateOf(storedValue.value) }

    Surface {
        Column(
            modifier = Modifier
                .wrapContentHeight()
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(name)
            Spacer(modifier = Modifier.height(8.dp))
            Column {
                items.forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = pair.key == selectedItemState,
                                enabled = pair.key != selectedItemState,
                                onClick = {
                                    selectedItemState = pair.key
                                    onSelect(pair.key)
                                },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = pair.key == selectedItemState,
                            onClick = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = pair.value
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun SelectDialog(
    name: String,
    storedValue: State<String>,
    items: PersistentList<String>,
    onSelect: (String) -> Unit
) {
    // storage for new input
    var selectedItemState by remember { mutableStateOf(storedValue.value) }

    Surface {
        Column(
            modifier = Modifier
                .wrapContentHeight()
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(name)
            Spacer(modifier = Modifier.height(8.dp))
            Column {
                items.forEach { value ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = value == selectedItemState,
                                enabled = value != selectedItemState,
                                onClick = {
                                    selectedItemState = value
                                    onSelect(value)
                                },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == selectedItemState,
                            onClick = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = value
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewSettingsSelector() {
    AppTheme {
        SettingsSelector(
            name = "Device name",
            state = remember { mutableStateOf("My phone") },
            items = persistentListOf(),
            onSave = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsSelectorWithIcon() {
    AppTheme {
        SettingsSelector(
            icon = { Icon(Icons.Default.Phone, null) },
            name = "Device name",
            state = remember { mutableStateOf("My phone") },
            items = persistentListOf(),
            onSave = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSelectDialog() {
    AppTheme {
        SelectDialog(
            name = "Device name",
            storedValue = remember { mutableStateOf("OnePlus") },
            items = persistentListOf("iPhone", "OnePlus", "PC", "Laptop", "Tablet"),
            onSelect = {}
        )
    }
}

@Preview
@Composable
private fun PreviewGenericSelectDialog() {
    AppTheme {
        SelectDialog(
            name = "Application theme",
            storedValue = remember { mutableStateOf(Theme.Light) },
            items = persistentMapOf(Theme.System to "System" , Theme.Light to "Light", Theme.Dark to "Dark"),
            onSelect = {}
        )
    }
}
