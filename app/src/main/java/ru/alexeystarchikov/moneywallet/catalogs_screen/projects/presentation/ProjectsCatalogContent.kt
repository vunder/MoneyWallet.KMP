package ru.alexeystarchikov.moneywallet.catalogs_screen.projects.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.ProjectUiModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProjectsCatalogContent(
    modifier: Modifier = Modifier,
    projects: ImmutableList<ProjectUiModel>,
    onAddClick: () -> Unit,
    onLongClick: (ProjectUiModel) -> Unit
) {
    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Default.Add, null)
            }
        }
    ) { contentPadding ->
        LazyColumn(modifier = Modifier.padding(contentPadding)) {
            items(items = projects, key = { it.id }) {
                Row(
                    modifier = modifier
                        .combinedClickable(onClick = {}, onLongClick = { onLongClick(it) })
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = it.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}