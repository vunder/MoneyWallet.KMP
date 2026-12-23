package ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.presentation

import ru.alexeystarchikov.moneywallet.presentation.treeIndent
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.domain.treeLevel

@Composable
fun ReceiversCatalogContent(
    modifier: Modifier = Modifier,
    receivers: ImmutableList<ReceiverUiModel>,
    onAddClick: () -> Unit,
    onLongClick: (ReceiverUiModel) -> Unit = {}
) {
    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(painterResource(Res.drawable.baseline_add_24), null)
            }
        }
    ) { contentPadding ->
        val groups = remember(receivers) {
            receivers.groupBy {
                // By the root name, so children stay with their parent
                it.fullName.firstOrNull()?.takeIf(Char::isLetter)?.toString() ?: "#"
            }
        }
        LazyColumn(modifier = Modifier) {
            groups.forEach { group ->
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
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
                items(items = group.value, key = { it.id }) {
                    Row(
                        modifier = modifier
                            .combinedClickable(onClick = {}, onLongClick = { onLongClick(it) })
                            .padding(16.dp)
                            .animateItem()
                    ) {
                        Text(
                            modifier = Modifier
                                .weight(1f)
                                .treeIndent(it.treeLevel),
                            text = it.name,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 18.sp
                            )
                        )
                    }
                }
            }
        }
    }
}
