@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.ReceiverUiModel
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@Composable
fun ReceiverSelectDialogContent(
    closestReceivers: ImmutableList<ReceiverUiModel> = persistentListOf(),
    receivers: ImmutableList<ReceiverUiModel>,
    scrollToItem: Uuid? = null,
    onQueryChange: (String) -> Unit,
    onSelected: (ReceiverUiModel) -> Unit,
    isSearchActive: Boolean = false,
    onAddReceiver: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        var searchQuery by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(isSearchActive) {
            if (isSearchActive) {
                focusRequester.requestFocus()
            } else {
                focusRequester.freeFocus()
            }
        }

        Row(Modifier.fillMaxWidth()) {
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    onQueryChange(it)
                },
                singleLine = true,
                placeholder = { Icon(Icons.Default.Search, null) },
                trailingIcon = if (onAddReceiver != null)
                    { -> IconButton(onAddReceiver) { Icon(Icons.Default.Add, null) } }
                else
                    null,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )
        }

        Spacer(modifier = Modifier.size(16.dp))

        val lazyListState = rememberLazyListState()
        if (scrollToItem != null && scrollToItem.isNotEmpty()) {
            var scrolled by remember { mutableStateOf(false) }
            if (!scrolled)
                LaunchedEffect(receivers) {
                    if (receivers.isNotEmpty()) {
                        val index = receivers.indexOfFirst { i -> i.id == scrollToItem }
                        lazyListState.scrollToItem(index.coerceAtLeast(0))
                        scrolled = true
                    }
                }
        }
        LazyColumn(state = lazyListState) {
            if (searchQuery.isEmpty()) {
                items(items = closestReceivers) {
                    DistancedReceiverListItem(
                        item = it,
                        onClick = { onSelected(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            items(
                items = receivers,
                key = { it.id }
            ) {
                ReceiverListItem(
                    item = it,
                    onClick = { onSelected(it) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ReceiverListItem(
    item: ReceiverUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 12.dp)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = item.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DistancedReceiverListItem(
    item: ReceiverUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 12.dp)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = item.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = when (item) {
                is ReceiverUiModel.KmDistancedReceiverUiModel ->
                    stringResource(id = R.string.receiver_distance_kilometers, item.value)

                is ReceiverUiModel.MDistancedReceiverUiModel ->
                    stringResource(id = R.string.receiver_distance_meters, item.value)

                else -> ""
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewSelectReceiverDialogContent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ReceiverSelectDialogContent(
            receivers = listOf(
                ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "Name 1"),
                ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "Name 2"),
                ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "Name 3")
            ).toImmutableList(),
            onQueryChange = {},
            onSelected = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewReceiverListItem() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ReceiverListItem(
            item = ReceiverUiModel.SimpleReceiverUiModel(
                Uuid.random(),
                "Some receiver"
            ),
            onClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewDistancedReceiverListItemKilometers() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        DistancedReceiverListItem(
            item = ReceiverUiModel.KmDistancedReceiverUiModel(
                Uuid.random(),
                "Some receiver",
                1.753
            ),
            onClick = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewDistancedReceiverListItemMeters() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        DistancedReceiverListItem(
            item = ReceiverUiModel.MDistancedReceiverUiModel(
                Uuid.random(),
                "Some receiver",
                14
            ),
            onClick = {}
        )
    }
}
