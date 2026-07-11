package ru.alexeystarchikov.moneywallet.preferences.database.presentation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import moneywallet.composeapp.generated.resources.AccountText
import moneywallet.composeapp.generated.resources.AmountText
import moneywallet.composeapp.generated.resources.CategoryText
import moneywallet.composeapp.generated.resources.ContactText
import moneywallet.composeapp.generated.resources.DateText
import moneywallet.composeapp.generated.resources.IsConfirmedText
import moneywallet.composeapp.generated.resources.MemoText
import moneywallet.composeapp.generated.resources.NumberText
import moneywallet.composeapp.generated.resources.ProjectText
import moneywallet.composeapp.generated.resources.ReceiverText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_reorder_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.transaction_editor_field_tags
import moneywallet.composeapp.generated.resources.transaction_set_location
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.dataExport.ExportField
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun ExportFieldsOrderDialog(
    fields: List<Pair<ExportField, Boolean>>,
    onConfirm: (List<Pair<ExportField, Boolean>>) -> Unit,
    onDismiss: () -> Unit
) {
    var data by remember(fields) { mutableStateOf(fields) }

    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            val lazyColumnState = rememberLazyListState()
            val state = rememberReorderableLazyListState(lazyColumnState) { from, to ->
                data = data.toMutableList().apply {
                    add(to.index, removeAt(from.index))
                }
            }
            LazyColumn(
                state = lazyColumnState,
                modifier = Modifier.fillMaxWidth()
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
                                        when (data[index].first) {
                                            ExportField.Account -> Res.string.AccountText
                                            ExportField.Date -> Res.string.DateText
                                            ExportField.Number -> Res.string.NumberText
                                            ExportField.Category -> Res.string.CategoryText
                                            ExportField.Receiver -> Res.string.ReceiverText
                                            ExportField.Project -> Res.string.ProjectText
                                            ExportField.Amount -> Res.string.AmountText
                                            ExportField.Confirmation -> Res.string.IsConfirmedText
                                            ExportField.Notes -> Res.string.MemoText
                                            ExportField.Tags -> Res.string.transaction_editor_field_tags
                                            ExportField.Location -> Res.string.transaction_set_location
                                            ExportField.Contact -> Res.string.ContactText
                                        }
                                    )
                                )

                            }

                            Icon(
                                modifier = Modifier.draggableHandle(),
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
                Text(text = stringResource(Res.string.dialog_cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(data) }) {
                Text(text = stringResource(Res.string.dialog_ok))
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
