package ru.alexeystarchikov.moneywallet.currencies.presentation

import android.view.KeyEvent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun <T> AutoCompleteTextField(
    label: String,
    value: State<String>,
    onValueChange: (String) -> Unit,
    suggestions: List<T>,
    onQuery: (T) -> Boolean,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onItemClick: (T) -> Unit,
    itemContent: @Composable (T) -> Unit,
    hasError: Boolean = false,
    errorText: String = "",
    onPressEnter: (() -> Unit)? = null
) {
    val filteredSuggestions = remember(value.value) {
        suggestions.filter { onQuery(it) }
    }
    var opened by remember { mutableStateOf(false) }
    val lazyListState = rememberLazyListState()
    val view = LocalView.current

    LazyColumn(
        state = lazyListState,
        modifier = modifier
            .animateContentSize()
            .heightIn(max = TextFieldDefaults.MinHeight * 6)
    ) {
        item {
            TextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .onKeyEvent {
                        if ((it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER
                                    || it.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) && onPressEnter != null
                        ) {
                            onPressEnter.invoke()
                            true
                        } else
                            false
                    },
                label = { Text(text = label) },
                value = value.value,
                onValueChange = {
                    opened = view.isFocused
                    onValueChange(it)
                },
                singleLine = true,
                keyboardOptions = keyboardOptions,
                isError = hasError,
                supportingText = if (hasError)
                    { -> Text(text = errorText) }
                else
                    null,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                trailingIcon = {
                    val hasClear by remember(value) {
                        derivedStateOf { value.value.isNotEmpty() }
                    }
                    if (hasClear) {
                        IconButton(onClick = { onValueChange("") }) {
                            Icon(Icons.Default.Clear, null)
                        }
                    }
                }
            )
        }
        if (opened && filteredSuggestions.isNotEmpty()) {
            items(filteredSuggestions) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            opened = false
                            onItemClick(item)
                        }
                        .padding(vertical = 4.dp)
                ) {
                    itemContent(item)
                }
            }
        }
    }
}

@Composable
fun QuerySearch(
    modifier: Modifier = Modifier,
    query: String,
    label: String,
    onDoneActionClick: () -> Unit = {},
    onClearClick: () -> Unit = {},
    onQueryChanged: (String) -> Unit
) {
    var showClearButton by remember { mutableStateOf(false) }

    TextField(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focusState ->
                showClearButton = (focusState.isFocused)
            },
        value = query,
        onValueChange = onQueryChanged,
        label = { Text(text = label) },
//        textStyle = MaterialTheme.typography.subtitle1,
        singleLine = true,
        trailingIcon = {
            if (showClearButton) {
                IconButton(onClick = { onClearClick() }) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = "Clear")
                }
            }

        },
        keyboardActions = KeyboardActions(onDone = {
            onDoneActionClick()
        }),
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Done,
            keyboardType = KeyboardType.Text
        )
    )
}
