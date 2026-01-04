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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.account_list_reorder
import moneywallet.composeapp.generated.resources.baseline_reorder_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.ImmutableList
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun <T : Any> ReorderItemsDialog(
    items: ImmutableList<Pair<T, String>>,
    onDismiss: () -> Unit,
    onConfirm: (List<T>) -> Unit
) {
    val list = remember { mutableStateListOf(*items.toTypedArray()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_list_reorder)) },
        text = {
            val lazyColumnState = rememberLazyListState()
            val reorderState = rememberReorderableLazyListState(lazyColumnState) { from, to ->
                list.add(to.index, list.removeAt(from.index))
            }

            LazyColumn(
                state = lazyColumnState
            ) {
                items(items = list, key = { it.first }) {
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
                                    .draggableHandle(),
                                painter = painterResource(Res.drawable.baseline_reorder_24),
                                contentDescription = null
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
            TextButton(onClick = {
                onConfirm(list.map { it.first })
            }) {
                Text(stringResource(Res.string.dialog_ok))
            }
        }
    )
}
