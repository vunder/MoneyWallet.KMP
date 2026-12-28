package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import moneywallet.reports.generated.resources.Res
import moneywallet.reports.generated.resources.account_list_reorder
import moneywallet.reports.generated.resources.baseline_reorder_24
import moneywallet.reports.generated.resources.dialog_cancel
import moneywallet.reports.generated.resources.dialog_ok
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun <T : Any> ReorderItemsDialog(
    items: ImmutableList<Pair<T, String>>,
    onDismiss: () -> Unit,
    onConfirm: (List<T>) -> Unit,
    /** Title of the group an item belongs to; an item can only be moved inside its group. Items must be sorted by group. */
    groupOf: (T) -> String? = { null }
) {
    val list = remember { mutableStateListOf(*items.toTypedArray()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_list_reorder)) },
        text = {
            val lazyColumnState = rememberLazyListState()
            val reorderState = rememberReorderableLazyListState(lazyColumnState) { from, to ->
                // Group headers are lazy items too, so lazy indexes don't match the list
                val fromIndex = list.indexOfFirst { it.first == from.key }
                val toIndex = list.indexOfFirst { it.first == to.key }
                if (fromIndex >= 0 && toIndex >= 0 && groupOf(list[fromIndex].first) == groupOf(list[toIndex].first))
                    list.add(toIndex, list.removeAt(fromIndex))
            }

            LazyColumn(
                state = lazyColumnState
            ) {
                list.groupBy { groupOf(it.first) }.forEach { (group, groupItems) ->
                    if (group != null) {
                        item(key = "group:$group") {
                            Text(
                                modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                                text = group,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(items = groupItems, key = { it.first }) {
                        ReorderableItem(reorderState, key = it.first) { isDragging ->
                            val elevation =
                                animateDpAsState(
                                    if (isDragging) 16.dp else 0.dp,
                                    label = "reorder"
                                )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .shadow(elevation.value)
                            ) {
                                Text(modifier = Modifier.weight(1f), text = it.second)
                                Icon(
                                    modifier = Modifier
                                        .padding(start = 16.dp)
                                        .draggableHandle()
                                        .testTag("reorder-handle"),
                                    painter = painterResource(Res.drawable.baseline_reorder_24),
                                    contentDescription = null
                                )
                            }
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
            TextButton(onClick = {
                onConfirm(list.map { it.first })
            }) {
                Text(stringResource(Res.string.dialog_ok))
            }
        }
    )
}
