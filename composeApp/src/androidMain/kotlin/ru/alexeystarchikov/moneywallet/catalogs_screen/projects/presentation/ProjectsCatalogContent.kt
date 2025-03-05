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
import androidx.compose.ui.unit.sp
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.Project
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalFoundationApi::class, ExperimentalUuidApi::class)
@Composable
fun ProjectsCatalogContent(
    modifier: Modifier = Modifier,
    projects: ImmutableList<Project>,
    onAddClick: () -> Unit,
    onLongClick: (Project) -> Unit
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
                        .padding(16.dp)
                        .animateItem()
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = it.name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 18.sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}