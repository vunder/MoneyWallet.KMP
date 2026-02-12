package ru.alexeystarchikov.moneywallet.reports.presentation.settings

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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_clear_24
import moneywallet.composeapp.generated.resources.baseline_search_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.report_settings_check_all
import moneywallet.composeapp.generated.resources.report_settings_tags
import moneywallet.composeapp.generated.resources.report_settings_tags_all_tags
import moneywallet.composeapp.generated.resources.report_settings_tags_with_any_tag_only
import moneywallet.composeapp.generated.resources.report_settings_tags_with_or_without
import moneywallet.composeapp.generated.resources.report_settings_tags_without_tags
import moneywallet.composeapp.generated.resources.report_settings_tags_without_tags_state
import moneywallet.composeapp.generated.resources.report_settings_uncheck_all
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import kotlin.math.min
import kotlin.uuid.Uuid

@Composable
fun getReportTagsSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val tags by viewModel.tags.collectAsState(initial = null)
    val withoutTags by viewModel.withoutTags.collectAsState(initial = false)
    return if (tags == null) {
        stringResource(
            if (withoutTags)
                Res.string.report_settings_tags_with_or_without
            else
                Res.string.report_settings_tags_with_any_tag_only
        )
    } else {
        val tagNames = ArrayList<String>()
        if (withoutTags) {
            tagNames.add(stringResource(Res.string.report_settings_tags_without_tags_state))
        }
        val allTags by viewModel.allTags.collectAsState(initial = emptyList())
        tagNames.addAll(allTags.filter { tags?.contains(it.id) == true }.map { it.name })
        val idx = tagNames.size.coerceIn(0, 3)
        var value = tagNames.subList(0, idx).joinToString(", ")
        if (tagNames.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneTagSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val tags by viewModel.tags.collectAsState(initial = null)
    return if (tags == null) {
        stringResource(Res.string.report_settings_tags_all_tags)
    } else {
        val tagNames = ArrayList<String>()
        val allTags by viewModel.allTags.collectAsState(initial = emptyList())
        tagNames.addAll(allTags.filter { tags?.contains(it.id) == true }.map { it.name })
        val idx = min(3, tagNames.size)
        var value = tagNames.subList(0, idx).joinToString(", ")
        if (tagNames.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun TagsSelectionDialog(
    allItems: List<Tag>,
    selected: List<Uuid>?,
    hasNoTagsOption: Boolean,
    allowNullTags: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Pair<List<Uuid>?, Boolean>) -> Unit
) {
    val selectedItems =
        remember(allItems, selected) {
            mutableStateListOf(
                *(selected ?: allItems.map { it.id }).toTypedArray()
            )
        }
    var noTagsSelectState by remember(allowNullTags) { mutableStateOf(allowNullTags) }

    var searchText by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(stringResource(Res.string.report_settings_tags)) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                stickyHeader {
                    Column(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        Row {
                            Button(onClick = {
                                selectedItems.clear()
                                selectedItems.addAll(allItems.map { it.id })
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
                                    painterResource(Res.drawable.baseline_search_24),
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

                        if (hasNoTagsOption)
                            Row(
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = noTagsSelectState,
                                        onClick = { noTagsSelectState = !noTagsSelectState },
                                        role = Role.Checkbox
                                    )
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = noTagsSelectState,
                                    onCheckedChange = null
                                )
                                Text(
                                    modifier = Modifier.padding(start = 16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    text = stringResource(Res.string.report_settings_tags_without_tags)
                                )
                            }
                    }
                }

                items(
                    items = allItems.filter { it.name.contains(searchText, true) },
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
                Text(stringResource(Res.string.dialog_cancel))
            }

        },
        confirmButton = {
            TextButton(
                enabled = (hasNoTagsOption && noTagsSelectState) || selectedItems.isNotEmpty(),
                onClick = {
                    onConfirm(
                        if (selectedItems.isEmpty() && noTagsSelectState)
                            Pair(emptyList(), noTagsSelectState)
                        else if (selectedItems.size != allItems.size)
                            Pair(
                                List(selectedItems.size) { selectedItems[it] },
                                noTagsSelectState
                            )
                        else
                            Pair(null, noTagsSelectState)
                    )
                }
            ) {
                Text(stringResource(Res.string.dialog_ok))
            }
        }
    )
}
