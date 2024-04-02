package ru.alexeystarchikov.moneywallet.presentation.dialogs

import android.util.Log
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
    onReceiverSelected: (Receiver) -> Unit,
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
                Log.d("", "request focus")
//                focusRequester.captureFocus()
//                focusRequester.requestFocus()
                requireFocus = false
            }
        }
//        LocalSoftwareKeyboardController.current
//        LocalFocusManager.current
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged {
                    Log.d(
                        "",
                        "FocusState=$it: hasFocus=${it.hasFocus} isFocused=${it.isFocused} isCaptured=${it.isCaptured}"
                    )
//                    if (!it.isCaptured) focusRequester.freeFocus()
                },
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                onQueryChange(it)
            },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) }
        )

        Spacer(modifier = Modifier.size(16.dp))

        val lazyListState = rememberLazyListState()
        if (scrollToItem != null && scrollToItem.isNotEmpty()) {
            var scrolled by remember { mutableStateOf(false) }
            LaunchedEffect(receivers) {
                if (receivers.isNotEmpty()) {
                    val index = receivers.indexOfFirst { i -> i.id == scrollToItem }
                    lazyListState.scrollToItem(index.coerceAtLeast(1))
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
                    onClick = { onReceiverSelected(item) },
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
            .padding(vertical = 16.dp)
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = item.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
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
            onReceiverSelected = {}
        )
    }
}
