package ru.alexeystarchikov.moneywallet.Reports.settings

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
import androidx.compose.runtime.Composable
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
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

@Composable
fun getReportReceiversSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val receivers = configuration.receivers
    val includeEmpty = configuration.considerEmptyReceiver()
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
        receiverNames.addAll(receivers.mapNotNull { database.receiverDao[it]?.name })
        var idx = min(3, receiverNames.size - if (includeEmpty) 1 else 0)
        idx = max(0, idx)
        var value = receiverNames.subList(0, idx).joinToString(", ")
        if (receivers.size > min(if (includeEmpty) 2 else 3, receivers.size)) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneReceiverSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val receivers = configuration.receivers
    return if (receivers == null) {
        stringResource(R.string.report_settings_receivers_all_not_empty_receiver)
    } else {
        var value =
            receivers.map { database.receiverDao[it] }.mapNotNull { it?.name }
                .take(3).joinToString(", ")
        if (receivers.size > 3) {
            value += ", ..."
        }
        value
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiversSelectDialog(
    title: String,
    receivers: List<Receiver>,
    selected: List<UUID>?,
    canHasEmptyReceiver: Boolean,
    includeEmptyReceiver: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Pair<List<UUID>?, Boolean>) -> Unit
) {
    val selectedItems =
        remember(receivers, selected) {
            mutableStateListOf(*(selected ?: receivers.map { it.id }).toTypedArray())
        }
    var includeEmptyReceiverState by remember { mutableStateOf(includeEmptyReceiver) }

    var searchText by rememberSaveable { mutableStateOf("") }
    var searchActive by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(title) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                item {
                    Row {
                        Button(onClick = { selectedItems.addAll(receivers.map { it.id }) }) {
                            Text(stringResource(id = R.string.report_settings_check_all))
                        }
                        Button(
                            modifier = Modifier.padding(start = 8.dp),
                            onClick = { selectedItems.clear() }) {
                            Text(stringResource(id = R.string.report_settings_uncheck_all))
                        }
                    }
                }
                item {
                    SearchBar(
                        query = searchText,
                        onQueryChange = { searchText = it },
                        onSearch = {},
                        active = false,
                        onActiveChange = { searchActive = it },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { searchText = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = null)
                            }
                        }
                    ) {

                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = includeEmptyReceiverState,
                                onClick = { includeEmptyReceiverState = !includeEmptyReceiverState },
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
                onClick = { onDismiss() },
                modifier = Modifier.padding(8.dp),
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
                            Pair(selectedItems, includeEmptyReceiverState)
                        else
                            Pair(null, includeEmptyReceiverState)
                    )
                },
                modifier = Modifier.padding(8.dp),
            ) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}
