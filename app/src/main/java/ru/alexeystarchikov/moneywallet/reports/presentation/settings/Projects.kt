@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.reports.presentation.settings

import androidx.collection.mutableObjectListOf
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
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import ru.alexeystarchikov.moneywallet.reports.application.ReportSettingsViewModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Composable
fun getReportProjectsSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val projects by viewModel.projects.collectAsState(initial = null)
    val includeEmpty by viewModel.considerEmptyProject.collectAsState(initial = false)
    return if (projects == null) {
        stringResource(
            if (includeEmpty)
                R.string.report_settings_projects_any_project
            else
                R.string.report_settings_projects_all_not_empty_project
        )
    } else {
        val projectNames = ArrayList<String>()
        if (includeEmpty) {
            projectNames.add(stringResource(R.string.report_settings_projects_empty_project))
        }
        val allProjects by viewModel.allProjects.collectAsState(initial = emptyList())
        projectNames.addAll(allProjects.filter { projects?.contains(it.id) == true }
            .map { it.name })
        val idx = projectNames.size.coerceIn(0, 3)
        var value = projectNames.subList(0, idx).joinToString(", ")
        if (projectNames.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportAtLeastOneProjectSettingsValue(
    viewModel: ReportSettingsViewModel
): String {
    val projects by viewModel.projects.collectAsState(initial = null)
    return if (projects == null) {
        stringResource(R.string.report_settings_projects_all_not_empty_project)
    } else {
        val allProjects by viewModel.allProjects.collectAsState(initial = emptyList())
        var value = allProjects
            .filter { projects?.contains(it.id) == true }
            .map { it.name }
            .take(3)
            .joinToString(", ")
        if (projects!!.size > 3) {
            value += ", ..."
        }
        value
    }
}

@Composable
fun getReportSplitProjectsSettingsValue(value: State<Boolean>): String =
    stringResource(if (value.value) R.string.report_settings_split_projects_true else R.string.report_settings_split_projects_false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitProjectsSelectDialog(
    value: Boolean,
    onSelect: (Boolean?) -> Unit
) {
    BasicAlertDialog(onDismissRequest = { onSelect(null) }) {
        Card {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    style = MaterialTheme.typography.headlineSmall,
                    text = stringResource(id = R.string.report_settings_split_projects)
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
                        text = stringResource(id = R.string.report_settings_split_projects_false)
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
                        text = stringResource(id = R.string.report_settings_split_projects_true)
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectsSelectDialog(
    title: String,
    projects: List<ProjectWithLevel>,
    selected: List<Uuid>?,
    canHasEmptyProject: Boolean,
    includeEmptyProject: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Pair<List<Uuid>?, Boolean>) -> Unit
) {
    val selectedItems = remember(projects, selected) {
        mutableStateListOf(*(selected ?: projects.map { it.id }).toTypedArray())
    }
    var includeEmptyProjectState by remember { mutableStateOf(includeEmptyProject) }

    var searchText by remember { mutableStateOf("") }
    val filteredProjects = remember(projects, searchText) {
        if (searchText.isBlank())
            projects
        else {
            val directMatches = projects.filter { it.name.contains(searchText, true) }
            val result = mutableListOf<ProjectWithLevel>()
            for (match in directMatches) {
                result.add(match)
                var parentId = match.parentId
                while (parentId != null) {
                    val p = projects.find { it.id == parentId }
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
                Row {
                    Button(onClick = {
                        selectedItems.clear()
                        selectedItems.addAll(projects.map { it.id })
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

                if (canHasEmptyProject)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = includeEmptyProjectState,
                                onClick = { includeEmptyProjectState = !includeEmptyProjectState },
                                role = Role.Checkbox
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeEmptyProjectState,
                            onCheckedChange = null
                        )
                        Text(
                            modifier = Modifier.padding(start = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            text = stringResource(id = R.string.report_settings_projects_include_empty_project)
                        )
                    }
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(
                        items = filteredProjects,
                        key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selectedItems.contains(item.id),
                                    onClick = {
                                        val children = getChildrenIds(projects, item.id)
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
                enabled = (canHasEmptyProject && includeEmptyProjectState) || selectedItems.isNotEmpty(),
                onClick = {
                    onConfirm(
                        if (selectedItems.size != projects.size)
                            Pair(
                                List(selectedItems.size) { selectedItems[it] },
                                includeEmptyProjectState
                            )
                        else
                            Pair(null, includeEmptyProjectState)
                    )
                }
            ) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}

private fun getChildrenIds(
    items: List<ProjectWithLevel>,
    parentId: Uuid
): List<Uuid> {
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
