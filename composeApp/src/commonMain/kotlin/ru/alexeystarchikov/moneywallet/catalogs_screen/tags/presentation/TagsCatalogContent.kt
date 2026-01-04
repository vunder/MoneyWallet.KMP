package ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableMap
import ru.alexeystarchikov.moneywallet.models.Tag

@Composable
fun TagsCatalogContent(
    modifier: Modifier = Modifier,
    tags: ImmutableMap<String, List<Tag>>,
    onAddClick: () -> Unit,
    onLongClick: (Tag) -> Unit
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
            tags.forEach { group ->
                stickyHeader(key = group.key) {
                    Row(
                        modifier = Modifier
                            .fillParentMaxWidth()
                            .padding(4.dp)
                            .animateItem(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primary)
                                .size(45.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = group.key,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
                items(items = group.value, key = { it.id }) { tag ->
                    Row(
                        modifier = modifier
                            .combinedClickable(onClick = {}, onLongClick = { onLongClick(tag) })
                            .padding(16.dp)
                            .animateItem()
                    ) {
                        Text(
                            modifier = Modifier.weight(1f),
                            text = tag.name,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 20.sp
                            )
                        )
                    }
                }
            }
        }
    }
}
