package ru.alexeystarchikov.moneywallet.preferences.presentation.components

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.BasicAlertDialog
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_save_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableMap
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.persistentMapOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SettingsSelector(
    icon: @Composable (RowScope.() -> Unit)? = null,
    name: String,
    description: String? = null,
    state: State<T>,
    items: ImmutableMap<T, String>,
    enabled: Boolean = true,
    onSave: (T) -> Unit
) {
    // if the dialog is visible
    var isDialogShown by remember { mutableStateOf(false) }

    // conditional visibility in dependence to state
    if (isDialogShown) {
        BasicAlertDialog(onDismissRequest = {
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else .5f)
            .clickable { if (enabled) isDialogShown = true }
            .padding(16.dp),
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
                ValueItem(text = description ?: items[state.value] ?: "")
            }
        }
    }
}

@Composable
private fun <T> SelectDialog(
    name: String,
    storedValue: State<T>,
    items: ImmutableMap<T, String>,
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

@Preview
@Composable
private fun PreviewSettingsSelectorWithIcon() {
    AppTheme {
        SettingsSelector(
            icon = { Icon(painterResource(Res.drawable.baseline_save_24), null) },
            name = "Device name",
            state = remember { mutableStateOf("My phone") },
            items = persistentMapOf(),
            onSave = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSelectDialog() {
    AppTheme {
        SelectDialog(
            name = "Application theme",
            storedValue = remember { mutableStateOf(Theme.Light) },
            items = persistentMapOf(
                Theme.System to "System",
                Theme.Light to "Light",
                Theme.Dark to "Dark"
            ),
            onSelect = {}
        )
    }
}
