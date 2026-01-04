package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.collection.mutableObjectListOf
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_clear_24
import moneywallet.composeapp.generated.resources.baseline_search_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.report_settings_check_all
import moneywallet.composeapp.generated.resources.report_settings_projects_include_empty_project
import moneywallet.composeapp.generated.resources.report_settings_uncheck_all
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import kotlin.uuid.Uuid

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
    var includeEmptyProjectState by remember(includeEmptyProject) {
        mutableStateOf(
            includeEmptyProject
        )
    }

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
                        Text(stringResource(Res.string.report_settings_check_all))
                    }
                    Button(
                        modifier = Modifier.padding(start = 8.dp),
                        onClick = { selectedItems.clear() }) {
                        Text(stringResource(Res.string.report_settings_uncheck_all))
                    }
                }

                TextField(
                    modifier = Modifier.padding(vertical = 8.dp),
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
                            text = stringResource(Res.string.report_settings_projects_include_empty_project)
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
                                text = CharArray(item.level * 5) { ' ' }.concatToString() + item.name
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.dialog_cancel))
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
                Text(stringResource(Res.string.dialog_ok))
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
