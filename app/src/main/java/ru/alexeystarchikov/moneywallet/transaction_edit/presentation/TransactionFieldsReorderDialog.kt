package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun TransactionFieldsReorderDialog(
    visibleState: State<Boolean>,
    fields: State<List<String>>
) {
    if (visibleState.value) {
        val list = remember { mutableStateListOf(*fields.value.toTypedArray()) }
        val reorderState = rememberReorderableLazyListState({ from, to ->
            list.add(to.index, list.removeAt(from.index))
        })
        LazyColumn(
            state = reorderState.listState,
            modifier = Modifier.reorderable(reorderState)
        ) {
            item {
                ReorderableItem(reorderableState = reorderState, key = "item-key") { isDragging ->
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
                        Text(modifier = Modifier.weight(1f), text = "item here") // <-- item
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
    }
}

@Preview
@Composable
private fun PreviewTransactionFieldsReorderDialog() {
    AppTheme {
        TransactionFieldsReorderDialog(
            visibleState = remember { mutableStateOf(true) },
            fields = remember {
                mutableStateOf(
                    listOf(
                        "DatePicker",
                        "AmountTextBox",
                        "CategorySelect",
                        "ReceiverSelect",
                        "AccountSelect",
                        "ConfirmationAndLocation",
                        "MemoEdit",
                        "ProjectSelect",
                        "NumberEdit",
                        "ContactEdit",
                        "TagsEdit"
                    )
                )
            }
        )
    }
}