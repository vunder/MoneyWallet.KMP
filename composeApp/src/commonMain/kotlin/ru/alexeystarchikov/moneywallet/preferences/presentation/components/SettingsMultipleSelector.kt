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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import moneywallet.composeapp.generated.resources.baseline_qr_code_scanner_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.ImmutableMap
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.persistentMapOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableMap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SettingsMultipleSelector(
    icon: @Composable (RowScope.() -> Unit)? = null,
    name: String,
    description: String? = null,
    items: ImmutableMap<T, String>,
    selected: ImmutableList<T>,
    enabled: Boolean = true,
    onSave: (List<T>) -> Unit
) {
    // if the dialog is visible
    var isDialogShown by remember { mutableStateOf(false) }

    // conditional visibility in dependence to state
    if (isDialogShown) {
        BasicAlertDialog(onDismissRequest = {
            // dismiss the dialog on touch outside
            isDialogShown = false
        }) {
            MultipleSelectDialog(
                title = name,
                items = items,
                values = selected,
                onSelect = {
                    // to dismiss dialog from within
                    isDialogShown = false
                    onSave(it)
                },
                onDismiss = { isDialogShown = false }
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else .5f)
            .clickable { isDialogShown = true }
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
                val summary = remember(description, items, selected) {
                    if (description.isNullOrBlank()) {
                        if (selected.isNotEmpty()) {
                            val slice = selected.take(3)
                            slice.map { items[it] }.joinToString(
                                ", ",
                                postfix = if (selected.size > slice.size) ", ..." else ""
                            )
                        } else {
                            ""
                        }
                    } else {
                        description
                    }
                }
                if (summary.isNotEmpty())
                    ValueItem(text = summary)
            }
        }
    }
}

@Composable
private fun <T> MultipleSelectDialog(
    title: String,
    items: ImmutableMap<T, String>,
    values: ImmutableList<T>,
    onSelect: (List<T>) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedItemsState = remember { mutableStateListOf<T>() }
    var init by remember { mutableStateOf(true) }

    if (init) {
        selectedItemsState.addAll(values)
        init = false
    }

    Surface {
        Column(
            modifier = Modifier
                .wrapContentHeight()
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Column {
                items.forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selectedItemsState.contains(pair.key),
                                onClick = {
                                    if (selectedItemsState.contains(pair.key))
                                        selectedItemsState.remove(pair.key)
                                    else
                                        selectedItemsState.add(pair.key)
                                },
                                role = Role.Checkbox
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedItemsState.contains(pair.key),
                            onCheckedChange = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = pair.value
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.size(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
                Spacer(modifier = Modifier.size(32.dp))
                TextButton(onClick = { onSelect(selectedItemsState) }) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewSettingsMultipleSelectorWithIcon() {
    AppTheme {
        SettingsMultipleSelector(
            icon = { Icon(painterResource(Res.drawable.baseline_qr_code_scanner_24), null) },
            name = "Device name",
            selected = persistentListOf<String>(),
            items = persistentMapOf(),
            description = "Possible value is: 111-222-333",
            onSave = {}
        )
    }
}


@Preview
@Composable
private fun PreviewSettingsMultipleSelectorWithoutValue() {
    AppTheme {
        SettingsMultipleSelector(
            name = "Device name",
            selected = persistentListOf<String>(),
            items = persistentMapOf(),
            onSave = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsMultipleSelectorWithValues() {
    AppTheme {
        SettingsMultipleSelector(
            name = "Device name",
            selected = persistentListOf("1", "3"),
            items = (1..5).associate { it.toString() to "Value of $it" }.toImmutableMap(),
            onSave = {}
        )
    }
}

@Preview
@Composable
private fun PreviewSettingsMultipleSelectorWithManyValues() {
    AppTheme {
        SettingsMultipleSelector(
            name = "Device name",
            selected = persistentListOf("1", "3", "4", "5"),
            items = (1..5).associate { it.toString() to "Value of $it" }.toImmutableMap(),
            onSave = {}
        )
    }
}

@Preview
@Composable
private fun PreviewMultipleSelectDialog() {
    AppTheme {
        MultipleSelectDialog(
            title = "Application theme",
            items = persistentMapOf(
                Theme.System to "System",
                Theme.Light to "Light",
                Theme.Dark to "Dark"
            ),
            values = persistentListOf(Theme.Light, Theme.System),
            onSelect = {},
            onDismiss = {}
        )
    }
}
