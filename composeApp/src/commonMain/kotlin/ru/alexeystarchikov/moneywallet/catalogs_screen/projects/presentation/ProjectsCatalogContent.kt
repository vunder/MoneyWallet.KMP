package ru.alexeystarchikov.moneywallet.catalogs_screen.projects.presentation

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.models.Project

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
                Icon(painterResource(Res.drawable.baseline_add_24), null)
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
