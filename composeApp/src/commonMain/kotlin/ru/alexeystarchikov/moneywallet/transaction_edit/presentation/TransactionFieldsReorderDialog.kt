package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import moneywallet.composeapp.generated.resources.EmptyText
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_reorder_24
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.getSafeDateFormat
import ru.alexeystarchikov.moneywallet.helpers.getSafeTimeFormat
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.AccountComponent
import ru.alexeystarchikov.moneywallet.presentation.AmountComponent
import ru.alexeystarchikov.moneywallet.presentation.CategoryComponent
import ru.alexeystarchikov.moneywallet.presentation.ConfirmationComponent
import ru.alexeystarchikov.moneywallet.presentation.ContactComponent
import ru.alexeystarchikov.moneywallet.presentation.MemoComponent
import ru.alexeystarchikov.moneywallet.presentation.ProjectComponent
import ru.alexeystarchikov.moneywallet.presentation.ReceiverComponent
import ru.alexeystarchikov.moneywallet.presentation.TagsComponent
import ru.alexeystarchikov.moneywallet.presentation.UseLocationComponent
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFieldsReorderDialog(
    visibleState: State<Boolean>,
    fields: State<List<String>>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    if (visibleState.value) {
        val list = remember { mutableStateListOf(*fields.value.toTypedArray()) }
        val lazyColumnState = rememberLazyListState()
        val reorderState = rememberReorderableLazyListState(lazyColumnState) { from, to ->
            list.add(to.index, list.removeAt(from.index))
        }

        BasicAlertDialog(onDismissRequest = onDismiss) {
            Column(
                Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .padding(16.dp)
            ) {
                LazyColumn(
                    state = lazyColumnState,
                    modifier = Modifier.weight(1f)
                ) {
                    items(items = list, key = { it }) {
                        ReorderableItem(state = reorderState, key = it) { isDragging ->
                            val elevation =
                                animateDpAsState(
                                    if (isDragging) 16.dp else 0.dp,
                                    label = "reorder"
                                )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .shadow(elevation.value),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ItemContent(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp), item = it
                                )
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(Res.string.dialog_cancel))
                    }
                    Spacer(modifier = Modifier.size(16.dp))
                    TextButton(onClick = { onConfirm(list.toList()) }) {
                        Text(stringResource(Res.string.dialog_ok))
                    }
                }
            }
        }
    }
}

@OptIn(FormatStringsInDatetimeFormats::class)
@Composable
private fun ItemContent(modifier: Modifier = Modifier, item: String) {
    val emptyText = stringResource(Res.string.EmptyText)
    when (item) {
        "DatePicker" -> {
            val date = remember {
                mutableStateOf(
                    TransactionDate(
                        null,
                        dateText = currentPlatform.shortDateFormat.getSafeDateFormat()
                            .format(currentLocalDateTime().date),
                        timeText = currentPlatform.shortTimeFormat.getSafeTimeFormat()
                            .format(currentLocalDateTime().time),
                        currentLocalDateTime()
                    )
                )
            }
            Row(
                modifier = modifier,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DateComponent(date) {}
                TimeComponent(date) {}
            }
        }

        "AmountTextBox" -> {
            AmountComponent(
                modifier = modifier,
                amountText = remember { mutableStateOf("") },
                onClick = {}
            )
        }

        "CategorySelect" -> {
            CategoryComponent(
                modifier = modifier,
                valueText = remember { mutableStateOf(emptyText) },
                onClick = {},
                onClear = {}
            )
        }

        "ReceiverSelect" -> {
            ReceiverComponent(
                modifier = modifier,
                value = remember { mutableStateOf(emptyText) },
                onClick = {},
                onClear = {}
            )
        }

        "AccountSelect" -> {
            AccountComponent(
                modifier = modifier,
                accountText = "Some account",
                balanceText = "$123",
                onClick = {}
            )
        }

        "ConfirmationAndLocation" -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ConfirmationComponent(
                    value = remember { mutableStateOf(false) },
                    onChange = {}
                )
                UseLocationComponent(
                    value = remember { mutableStateOf(true) },
                    onChange = {}
                )
            }
        }

        "MemoEdit" -> {
            MemoComponent(
                modifier = modifier,
                value = remember { mutableStateOf("") },
                onChange = {}
            )
        }

        "ProjectSelect" -> {
            ProjectComponent(
                modifier = modifier,
                valueText = remember { mutableStateOf(emptyText) },
                onClick = {},
                onClear = {}
            )
        }

        "NumberEdit" -> {
            NumberComponent(
                modifier = modifier,
                value = remember { mutableStateOf("") },
                onChange = {},
                onGenerate = {}
            )
        }

        "ContactEdit" -> {
            ContactComponent(
                modifier = modifier,
                value = remember { mutableStateOf("") },
                onChange = {},
                suggestions = remember { mutableStateOf(persistentListOf()) }
            )
        }

        "TagsEdit" -> {
            TagsComponent(
                modifier = modifier,
                tags = persistentListOf(),
                allTags = persistentListOf(),
                onAddTag = {},
                onRemoveTag = {},
            )
        }

        else -> Text(modifier = modifier, text = item)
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
            },
            onConfirm = {},
            onDismiss = {}
        )
    }
}
