package ru.alexeystarchikov.moneywallet.Reports.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultipleSelectionDialog(
    title: String,
    allItems: List<Pair<UUID, String>>,
    selectedIds: List<UUID>,
    onDismiss: () -> Unit,
    onConfirm: (List<UUID>?) -> Unit
) {
    val selectedItems = remember(selectedIds) { mutableStateListOf(*selectedIds.toTypedArray()) }

    var searchText by rememberSaveable { mutableStateOf("") }
    var searchActive by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(title) },
        text = {
            Column {
                Row {
                    Button(onClick = { selectedItems.addAll(allItems.map { it.first }) }) {
                        Text(stringResource(id = R.string.report_settings_check_all))
                    }
                    Button(
                        modifier = Modifier.padding(start = 8.dp),
                        onClick = { selectedItems.clear() }) {
                        Text(stringResource(id = R.string.report_settings_uncheck_all))
                    }
                }

                TextField(
                    modifier = Modifier.padding(vertical = 8.dp),
                    value = searchText,
                    onValueChange = { searchText = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        val hasClear by remember(searchText) {
                            derivedStateOf { searchText.isNotEmpty() }
                        }
                        if (hasClear) {
                            IconButton(onClick = { searchText = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = null)
                            }
                        }
                    }
                )

                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(
                        items = allItems.filter { it.second.contains(searchText, true) },
                        key = { it.first }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selectedItems.contains(item.first),
                                    onClick = {
                                        if (selectedItems.contains(item.first))
                                            selectedItems.remove(item.first)
                                        else
                                            selectedItems.add(item.first)
                                    },
                                    role = Role.Checkbox
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selectedItems.contains(item.first),
                                onCheckedChange = null
                            )
                            Text(
                                modifier = Modifier.padding(start = 16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                text = item.second
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { onDismiss() }
            ) {
                Text(stringResource(id = R.string.dialog_cancel))
            }

        },
        confirmButton = {
            TextButton(
                enabled = selectedItems.isNotEmpty(),
                onClick = {
                    onConfirm(
                        if (selectedItems.size != allItems.size)
                            selectedItems
                        else
                            null
                    )
                }
            ) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}
