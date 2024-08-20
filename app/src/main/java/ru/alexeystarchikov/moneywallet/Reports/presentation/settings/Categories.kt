package ru.alexeystarchikov.moneywallet.Reports.presentation.settings

import androidx.collection.mutableObjectListOf
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.application.ReportSettingsViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import java.util.UUID

@Composable
fun getReportCategoriesSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val categories by viewModel.categories.collectAsState(initial = null)
    val includeEmpty by viewModel.considerEmptyCategory.collectAsState(initial = false)
    return if (categories == null) {
        stringResource(
            if (includeEmpty)
                R.string.report_settings_categories_any_category
            else
                R.string.report_settings_categories_all_not_empty_category
        )
    } else {
        val allCategories by viewModel.allCategories.collectAsState(initial = emptyList())
        val categoryNames = ArrayList<String>()
        if (includeEmpty) {
            categoryNames.add(stringResource(R.string.report_settings_categories_empty_category))
        }
        categoryNames.addAll(allCategories.filter { categories?.contains(it.id) == true }
            .map { it.name })
        val idx = categoryNames.size.coerceIn(0, 3)
        var value = categoryNames.subList(0, idx).joinToString(", ")
        if (categoryNames.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportIncomeCategoriesSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val categories by viewModel.categories.collectAsState(initial = null)
    return if (categories == null) {
        stringResource(R.string.report_settings_categories_all_income_categories)
    } else {
        val allCategories by viewModel.allCategories.collectAsState(initial = emptyList())
        var value = allCategories.filter { categories?.contains(it.id) == true }.map { it.name }
            .take(3).joinToString(", ")
        if (categories!!.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportExpenseCategoriesSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val categories by viewModel.categories.collectAsState(initial = null)
    return if (categories == null) {
        stringResource(R.string.report_settings_categories_all_expense_categories)
    } else {
        val allCategories by viewModel.allCategories.collectAsState(initial = emptyList())
        var value = allCategories.filter { categories?.contains(it.id) == true }.map { it.name }
            .take(3).joinToString(", ")
        if (categories!!.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportSeveralCategoriesSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val selectedCategories by viewModel.severalCategories.collectAsState(initial = emptyList())
    val allCategories by viewModel.allCategories.collectAsState(initial = emptyList())
    return if (selectedCategories == null) {
        "???"
    } else {
        var value = allCategories.filter { selectedCategories.contains(it.id) }.map { it.name }
            .take(3).joinToString(", ")
        if (selectedCategories.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportSplitCategoriesSettingsValue(value: State<Boolean>): String =
    stringResource(if (value.value) R.string.report_settings_split_categories_true else R.string.report_settings_split_categories_false)

@Composable
fun getReportIncludeSubcategoriesSettingsValue(value: State<Boolean>): String =
    stringResource(if (value.value) R.string.report_settings_include_subcategories_true else R.string.report_settings_include_subcategories_false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitCategoriesSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) {
    BasicAlertDialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.report_settings_split_categories)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = !value,
                            enabled = value,
                            onClick = { onSelect(false) },
                            role = Role.RadioButton
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !value,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        text = stringResource(id = R.string.report_settings_split_categories_false)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = value,
                            enabled = !value,
                            onClick = { onSelect(true) },
                            role = Role.RadioButton
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = value,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        text = stringResource(id = R.string.report_settings_split_categories_true)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncludeSubcategoriesSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) {
    BasicAlertDialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.report_settings_include_subcategories)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = !value,
                            enabled = value,
                            onClick = { onSelect(false) },
                            role = Role.RadioButton
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = !value,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        text = stringResource(id = R.string.report_settings_include_subcategories_false)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = value,
                            enabled = !value,
                            onClick = { onSelect(true) },
                            role = Role.RadioButton
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = value,
                        onClick = null
                    )
                    Text(
                        modifier = Modifier.padding(start = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        text = stringResource(id = R.string.report_settings_include_subcategories_true)
                    )
                }
            }
        }
    }
}

@Composable
fun CategoriesSelectDialog(
    title: String,
    categories: List<CategoryWithLevel>,
    selected: List<UUID>?,
    canHasEmptyCategory: Boolean,
    includeEmptyCategory: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Pair<List<UUID>?, Boolean>) -> Unit
) {
    val selectedItems = remember(categories, selected) {
        mutableStateListOf(*(selected ?: categories.map { it.id }).toTypedArray())
    }
    var includeEmptyCategoryState by remember { mutableStateOf(includeEmptyCategory) }

    var searchText by remember { mutableStateOf("") }
    val filteredCategories = remember(categories, searchText) {
        if (searchText.isBlank())
            categories
        else {
            val directMatches = categories.filter { it.name.contains(searchText, true) }
            val result = mutableListOf<CategoryWithLevel>()
            for (match in directMatches) {
                result.add(match)
                var parentId = match.parentId
                while (parentId != null) {
                    val p = categories.find { it.id == parentId }
                    p?.let { result.add(it) }
                    parentId = p?.parentId
                }
            }
            result.distinctBy { it.id }.sortedBy { it.fullName }
        }
    }

    AlertDialog(
        onDismissRequest = { onDismiss() },
        title = { Text(title) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Button(onClick = { selectedItems.addAll(categories.map { it.id }) }) {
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

                if (canHasEmptyCategory)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = includeEmptyCategoryState,
                                onClick = {
                                    includeEmptyCategoryState = !includeEmptyCategoryState
                                },
                                role = Role.Checkbox
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeEmptyCategoryState,
                            onCheckedChange = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = stringResource(id = R.string.report_settings_categories_include_empty_category)
                        )
                    }

                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(
                        items = filteredCategories,
                        key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selectedItems.contains(item.id),
                                    onClick = {
                                        val children = getChildrenIds(categories, item.id)
                                        if (selectedItems.contains(item.id))
                                            selectedItems.removeAll(children)
                                        else
                                            selectedItems.addAll(children - selectedItems)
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
                                text = String(CharArray(item.level * 5)).replace(
                                    '\u0000',
                                    ' '
                                ) + item.name
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(
                enabled = (canHasEmptyCategory && includeEmptyCategoryState) || selectedItems.isNotEmpty(),
                onClick = {
                    onConfirm(
                        if (selectedItems.size != categories.size)
                            Pair(
                                List(selectedItems.size) { selectedItems[it] },
                                includeEmptyCategoryState
                            )
                        else
                            Pair(null, includeEmptyCategoryState)
                    )
                }
            ) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}

private fun getChildrenIds(
    items: List<CategoryWithLevel>,
    parentId: UUID
): List<UUID> {
    val queue = mutableObjectListOf(parentId)
    val result = mutableListOf(parentId)
    while (queue.isNotEmpty()) {
        val id = queue[0]
        queue.removeAt(0)
        val children = items.filter { it.parentId == id }
        children.map { it.id }.let { ids ->
            queue.addAll(ids)
            result.addAll(ids)
        }
    }
    return result
}
