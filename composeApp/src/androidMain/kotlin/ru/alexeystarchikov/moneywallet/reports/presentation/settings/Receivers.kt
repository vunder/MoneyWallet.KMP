@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Composable
fun getReportReceiversSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val receivers by viewModel.receivers.collectAsState(initial = null)
    val includeEmpty by viewModel.considerEmptyReceiver.collectAsState(initial = false)
    return if (receivers == null) {
        stringResource(
            if (includeEmpty)
                R.string.report_settings_receivers_any_receiver
            else
                R.string.report_settings_receivers_all_not_empty_receiver
        )
    } else {
        val receiverNames = ArrayList<String>()
        if (includeEmpty) {
            receiverNames.add(stringResource(R.string.report_settings_receivers_empty_receiver))
        }
        val allReceivers by viewModel.allReceivers.collectAsState(initial = emptyList())
        receiverNames.addAll(allReceivers.filter { receivers?.contains(it.id) == true }
            .map { it.name })
        val idx = receiverNames.size.coerceIn(0, 3)
        var value = receiverNames.subList(0, idx).joinToString(", ")
        if (receiverNames.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneReceiverSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val receivers by viewModel.receivers.collectAsState(initial = null)
    return if (receivers == null) {
        stringResource(R.string.report_settings_receivers_all_not_empty_receiver)
    } else {
        val allReceivers by viewModel.allReceivers.collectAsState(initial = emptyList())
        var value =
            allReceivers.filter { receivers?.contains(it.id) == true }.map { it.name }
                .take(3).joinToString(", ")
        if (receivers!!.size > 3) {
            value += ", ..."
        }
        value
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReceiversSelectDialog(
    title: String,
    receivers: List<Receiver>,
    selected: List<Uuid>?,
    canHasEmptyReceiver: Boolean,
    includeEmptyReceiver: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Pair<List<Uuid>?, Boolean>) -> Unit
) {
    val selectedItems =
        remember(receivers, selected) {
            mutableStateListOf(*(selected ?: receivers.map { it.id }).toTypedArray())
        }
    var includeEmptyReceiverState by remember { mutableStateOf(includeEmptyReceiver) }

    var searchText by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(title) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                stickyHeader {
                    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        Row {
                            Button(onClick = {
                                selectedItems.clear()
                                selectedItems.addAll(receivers.map { it.id })
                            }) {
                                Text(stringResource(id = R.string.report_settings_check_all))
                            }
                            Button(
                                modifier = Modifier.padding(start = 8.dp),
                                onClick = { selectedItems.clear() }) {
                                Text(stringResource(id = R.string.report_settings_uncheck_all))
                            }
                        }

                        TextField(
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
                            },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            )
                        )

                        if (canHasEmptyReceiver)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .selectable(
                                        selected = includeEmptyReceiverState,
                                        onClick = {
                                            includeEmptyReceiverState = !includeEmptyReceiverState
                                        },
                                        role = Role.Checkbox
                                    )
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = includeEmptyReceiverState,
                                    onCheckedChange = null
                                )
                                Text(
                                    modifier = Modifier.padding(start = 16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    text = stringResource(id = R.string.report_settings_receivers_include_empty_receiver)
                                )
                            }
                    }
                }

                items(
                    items = receivers.filter { it.name.contains(searchText, true) },
                    key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selectedItems.contains(item.id),
                                onClick = {
                                    if (selectedItems.contains(item.id))
                                        selectedItems.remove(item.id)
                                    else
                                        selectedItems.add(item.id)
                                },
                                role = Role.Checkbox
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedItems.contains(item.id),
                            onCheckedChange = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = item.name
                        )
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
                enabled = (canHasEmptyReceiver && includeEmptyReceiverState) || selectedItems.isNotEmpty(),
                onClick = {
                    onConfirm(
                        if (selectedItems.size != receivers.size)
                            Pair(
                                List(selectedItems.size) { selectedItems[it] },
                                includeEmptyReceiverState
                            )
                        else
                            Pair(null, includeEmptyReceiverState)
                    )
                }
            ) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}
