package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import ru.alexeystarchikov.moneywallet.R
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Composable
fun ReorderItemsDialog(
    items: List<Pair<Uuid, String>>,
    onDismiss: () -> Unit,
    onConfirm: (List<Uuid>) -> Unit
) {
    val list = remember { mutableStateListOf(*items.toTypedArray()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.account_list_reorder)) },
        text = {
            val reorderState = rememberReorderableLazyListState({ from, to ->
                list.add(to.index, list.removeAt(from.index))
            })

            LazyColumn(
                state = reorderState.listState,
                modifier = Modifier.reorderable(reorderState)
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
                                    .detectReorder(reorderState),
                                imageVector = Icons.Default.Menu,
                                contentDescription = null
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
            TextButton(onClick = {
                onConfirm(list.map { it.first })
            }) {
                Text(stringResource(id = R.string.dialog_ok))
            }
        }
    )
}
