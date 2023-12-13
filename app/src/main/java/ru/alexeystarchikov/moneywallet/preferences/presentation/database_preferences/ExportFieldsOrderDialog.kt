package ru.alexeystarchikov.moneywallet.preferences.presentation.database_preferences

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dataExport.ExportField
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ExportFieldsOrderDialog(
    fields: List<Pair<ExportField, Boolean>>,
    onConfirm: (List<Pair<ExportField, Boolean>>) -> Unit,
    onDismiss: () -> Unit
) {
    var data by remember { mutableStateOf(fields) }

    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            val state = rememberReorderableLazyListState({ from, to ->
                data = data.toMutableList().apply {
                    add(to.index, removeAt(from.index))
                }
            })
            LazyColumn(
                state = state.listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .reorderable(state)
            ) {
                items(count = data.size, key = { data[it].first }) { index ->
                    ReorderableItem(state = state, key = data[index].first) { isDragging ->
                        val elevation =
                            animateDpAsState(if (isDragging) 16.dp else 0.dp, label = "reorder")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(elevation.value)
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .selectable(
                                        selected = data[index].second,
                                        onClick = {
                                            data = data
                                                .toMutableList()
                                                .apply {
                                                    this[index] =
                                                        this[index].copy(second = !this[index].second)
                                                }
                                        },
                                        role = Role.Checkbox
                                    )
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = data[index].second,
                                    onCheckedChange = null,
                                )
                                Text(
                                    modifier = Modifier.padding(start = 16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    text = stringResource(
                                        id = when (data[index].first) {
                                            ExportField.Account -> R.string.AccountText
                                            ExportField.Date -> R.string.DateText
                                            ExportField.Number -> R.string.NumberText
                                            ExportField.Category -> R.string.CategoryText
                                            ExportField.Receiver -> R.string.ReceiverText
                                            ExportField.Project -> R.string.ProjectText
                                            ExportField.Amount -> R.string.AmountText
                                            ExportField.Confirmation -> R.string.IsConfirmedText
                                            ExportField.Notes -> R.string.MemoText
                                            ExportField.Tags -> R.string.transaction_editor_field_tags
                                            ExportField.Location -> R.string.transaction_set_location
                                            ExportField.Contact -> R.string.ContactText
                                        }
                                    )
                                )

                            }

                            Icon(
                                modifier = Modifier
                                    .detectReorder(state),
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
                Text(text = stringResource(id = R.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(data) }) {
                Text(text = stringResource(id = R.string.dialog_ok))
            }
        }
    )
}

@Preview
@Composable
fun PreviewExportFieldsOrderDialog() {
    AppTheme {
        ExportFieldsOrderDialog(
            fields = ExportField.entries.map { it to true },
            onConfirm = {},
            onDismiss = {}
        )
    }
}