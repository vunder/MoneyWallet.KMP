package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import java.util.UUID

@Composable
fun SelectReceiverDialogContent(
    receivers: ImmutableList<Receiver>,
    scrollToItem: UUID? = null,
    onQueryChange: (String) -> Unit,
    onSelected: (Receiver) -> Unit,
    isSearchActive: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        var searchQuery by remember { mutableStateOf("") }
        val focusRequester = remember { FocusRequester() }
        var requireFocus by remember { mutableStateOf(isSearchActive) }
        LaunchedEffect(Unit) {
            if (requireFocus) {
                focusRequester.requestFocus()
                requireFocus = false
            }
        }

        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                onQueryChange(it)
            },
            singleLine = true,
            placeholder = { Icon(Icons.Default.Search, null) }
        )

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
            items(
                items = receivers,
                key = { it.id }
            ) { item ->
                ReceiverListItem(
                    item = item,
                    onClick = { onSelected(item) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ReceiverListItem(item: Receiver, onClick: () -> Unit, modifier: Modifier = Modifier) {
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
            maxLines = 1,
            softWrap = false
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewSelectReceiverDialogContent() {
    AppTheme {
        SelectReceiverDialogContent(
            receivers = listOf(
                Receiver(UUID.randomUUID(), "Name 1"),
                Receiver(UUID.randomUUID(), "Name 2"),
                Receiver(UUID.randomUUID(), "Name 3")
            ).toImmutableList(),
            onQueryChange = {},
            onSelected = {}
        )
    }
}
