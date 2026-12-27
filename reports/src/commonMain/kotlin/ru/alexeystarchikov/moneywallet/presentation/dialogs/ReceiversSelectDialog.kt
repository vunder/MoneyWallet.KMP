package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.baseline_clear_24
import moneywallet.reports.generated.resources.dialog_cancel
import moneywallet.reports.generated.resources.dialog_ok
import moneywallet.reports.generated.resources.report_settings_check_all
import moneywallet.reports.generated.resources.report_settings_receivers_include_empty_receiver
import moneywallet.reports.generated.resources.report_settings_uncheck_all
import moneywallet.uikit.generated.resources.Res as UikitRes
import moneywallet.uikit.generated.resources.baseline_search_24
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.dao.pojo.ReceiverWithLevel
import ru.alexeystarchikov.moneywallet.presentation.treeIndent
import kotlin.uuid.Uuid

@Composable
fun ReceiversSelectDialog(
    title: String,
    receivers: ImmutableList<ReceiverWithLevel>,
    selected: ImmutableList<Uuid>?,
    canHasEmptyReceiver: Boolean,
    includeEmptyReceiver: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Pair<List<Uuid>?, Boolean>) -> Unit
) {
    val selectedItems =
        remember(receivers, selected) {
            mutableStateSetOf(*(selected ?: receivers.map { it.id }).toTypedArray())
        }
    var includeEmptyReceiverState by remember(includeEmptyReceiver) {
        mutableStateOf(
            includeEmptyReceiver
        )
    }

    var searchText by rememberSaveable { mutableStateOf("") }
    val visibleReceivers = remember(receivers, searchText) { receivers.searchWithParents(searchText) }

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
                                Text(stringResource(Res.string.report_settings_check_all))
                            }
                            Button(
                                modifier = Modifier.padding(start = 8.dp),
                                onClick = { selectedItems.clear() }) {
                                Text(stringResource(Res.string.report_settings_uncheck_all))
                            }
                        }

                        TextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            leadingIcon = {
                                Icon(
                                    painterResource(UikitRes.drawable.baseline_search_24),
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {
                                val hasClear by remember(searchText) {
                                    derivedStateOf { searchText.isNotEmpty() }
                                }
                                if (hasClear) {
                                    IconButton(onClick = { searchText = "" }) {
                                        Icon(
                                            painterResource(Res.drawable.baseline_clear_24),
                                            contentDescription = null
                                        )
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
                                    text = stringResource(Res.string.report_settings_receivers_include_empty_receiver)
                                )
                            }
                    }
                }

                items(
                    items = visibleReceivers,
                    key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selectedItems.contains(item.id),
                                onClick = {
                                    val branch = receivers.branchIds(item.id)
                                    if (selectedItems.contains(item.id))
                                        selectedItems.removeAll(branch)
                                    else
                                        selectedItems.addAll(branch)
                                },
                                role = Role.Checkbox
                            )
                            .treeIndent(item.level)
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
                Text(stringResource(Res.string.dialog_cancel))
            }

        },
        confirmButton = {
            TextButton(
                enabled = (canHasEmptyReceiver && includeEmptyReceiverState) || selectedItems.isNotEmpty(),
                onClick = {
                    onConfirm(
                        if (selectedItems.size != receivers.size)
                            Pair(
                                selectedItems.toList(),
                                includeEmptyReceiverState
                            )
                        else
                            Pair(null, includeEmptyReceiverState)
                    )
                }
            ) {
                Text(stringResource(Res.string.dialog_ok))
            }
        }
    )
}

/** Receivers whose full name contains [text], together with all their parents. The tree order is kept. */
private fun List<ReceiverWithLevel>.searchWithParents(text: String): List<ReceiverWithLevel> {
    if (text.isBlank()) return this
    val byId = associateBy { it.id }
    val visible = mutableSetOf<Uuid>()
    for (match in filter { (it.fullName ?: it.name).contains(text, true) }) {
        var current: ReceiverWithLevel? = match
        while (current != null && visible.add(current.id))
            current = byId[current.parentId]
    }
    return filter { it.id in visible }
}

/** IDs of the receiver [id] and all its descendants. Expects the tree order, where children go after their parent. */
private fun List<ReceiverWithLevel>.branchIds(id: Uuid): Set<Uuid> {
    val branch = mutableSetOf(id)
    for (receiver in this)
        if (receiver.parentId in branch) branch.add(receiver.id)
    return branch
}
