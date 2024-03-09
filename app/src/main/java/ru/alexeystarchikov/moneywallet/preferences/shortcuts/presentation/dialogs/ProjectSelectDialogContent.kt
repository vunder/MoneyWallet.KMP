package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import java.util.UUID

@Composable
fun ProjectSelectDialogContent(
    viewModel: ProjectsViewModel,
    onProjectSelected: (UUID) -> Unit
) {
    val projects by viewModel.projectsTree.collectAsState(initial = emptyList())
    ProjectSelectDialogContentInternal(
        projects = projects.toImmutableList(),
        onQueryChange = { viewModel.setQuery(it) },
        onProjectSelected = onProjectSelected
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectSelectDialogContentInternal(
    projects: ImmutableList<Project>,
    onQueryChange: (String) -> Unit,
    onProjectSelected: (UUID) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        var searchQuery by remember { mutableStateOf("") }
        SearchBar(
            query = searchQuery,
            onQueryChange = {
                searchQuery = it
                onQueryChange(it)
            },
            onSearch = {
                searchQuery = it
                onQueryChange(it)
            },
            active = false,
            onActiveChange = { },
            leadingIcon = { Icon(Icons.Default.Search, null) }
        ) { }

        Spacer(modifier = Modifier.size(16.dp))

        LazyColumn {
            items(
                items = projects,
                key = { it.id }
            ) { item ->
                ProjectListItem(
                    name = item.name,
                    onClick = { onProjectSelected(item.id) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ProjectListItem(
    modifier: Modifier = Modifier,
    name: String,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 16.dp)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewProjectSelectDialogContentInternal() {
    AppTheme {
        ProjectSelectDialogContentInternal(
            projects = listOf(
                Project(UUID.randomUUID(), "Home"),
                Project(UUID.randomUUID(), "Pet"),
                Project(UUID.randomUUID(), "     Cat"),
                Project(UUID.randomUUID(), "     Dog"),
            ).toImmutableList(),
            onQueryChange = {},
            onProjectSelected = {}
        )
    }
}
