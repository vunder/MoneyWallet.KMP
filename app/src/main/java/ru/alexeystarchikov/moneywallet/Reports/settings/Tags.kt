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
import ru.alexeystarchikov.moneywallet.models.Tag
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

@Composable
fun getReportTagsSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val tags = configuration.tags
    return if (tags == null) {
        stringResource(
            if (configuration.withoutTags()) R.string.report_settings_tags_with_or_without else R.string.report_settings_tags_with_any_tag_only
        )
    } else {
        val tagNames = ArrayList<String>()
        val withoutTags = configuration.withoutTags()
        if (withoutTags) {
            tagNames.add(stringResource(R.string.report_settings_tags_without_tags_state))
        }
        tagNames.addAll(tags.mapNotNull { database.tagDao[it]?.name })
        var idx =
            min(3, tagNames.size - if (withoutTags && tags.isNotEmpty()) 1 else 0)
        idx = max(0, idx)
        var value = tagNames.subList(0, idx).joinToString(", ")
        if (tags.size > min(if (withoutTags) 2 else 3, tags.size)) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneTagSettingsValue(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase
): String {
    val tags = configuration.tags
    return if (tags == null) {
        stringResource(R.string.report_settings_tags_all_tags)
    } else {
        val tagNames = java.util.ArrayList<String>()
        tagNames.addAll(tags.mapNotNull { database.tagDao[it]?.name })
        val idx = min(3, tagNames.size)
        var value = tagNames.subList(0, idx).joinToString(", ")
        if (tags.size > min(3, tags.size)) {
            value += ", ..."
        }
        value
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsSelectionDialog(
    allItems: List<Tag>,
    selected: List<UUID>?,
    hasNoTagsOption: Boolean,
    allowNullTags: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Pair<List<UUID>?, Boolean>) -> Unit
) {
    val selectedItems =
        remember(allItems, selected) {
            mutableStateListOf(
                *(selected ?: allItems.map { it.id }).toTypedArray()
            )
        }
    var noTagsSelectState by remember { mutableStateOf(allowNullTags) }

    var searchText by rememberSaveable { mutableStateOf("") }
    var searchActive by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(stringResource(id = R.string.report_settings_tags)) },
        text = {
               LazyColumn(modifier = Modifier.fillMaxWidth()) {
                   item {
                       Row {
                           Button(onClick = { selectedItems.addAll(allItems.map { it.id }) }) {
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
                               text = stringResource(id = R.string.report_settings_tags_without_tags)
                           )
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
                onClick = { onDismiss() },
                modifier = Modifier.padding(8.dp),
            ) {
                Text(stringResource(id = R.string.dialog_cancel))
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
                            Pair(selectedItems, noTagsSelectState)
                        else
                            Pair(null, noTagsSelectState)
                    )
                },
                modifier = Modifier.padding(8.dp),
            ) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}
