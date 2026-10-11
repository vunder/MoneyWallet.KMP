package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import moneywallet.uikit.generated.resources.Res
import moneywallet.uikit.generated.resources.baseline_clear_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.ImmutableList

private val MenuMaxHeight = 240.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> AutoCompleteTextField(
    label: String,
    value: State<String>,
    onValueChange: (String) -> Unit,
    suggestions: ImmutableList<T>,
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
    val (allowExpanded, setExpanded) = remember { mutableStateOf(false) }
    val expanded = allowExpanded && filteredSuggestions.isNotEmpty() && value.value.isNotBlank()
    val softwareKeyboard = LocalSoftwareKeyboardController.current
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val (fieldSize, setFieldSize) = remember { mutableStateOf(IntSize.Zero) }
    val menuMaxHeightPx = with(LocalDensity.current) { MenuMaxHeight.toPx() }

    // Scroll the parent so the field plus the menu below it fit above the keyboard,
    // otherwise the user has to scroll, which dismisses the menu.
    LaunchedEffect(expanded) {
        if (expanded) {
            bringIntoViewRequester.bringIntoView(
                Rect(0f, 0f, fieldSize.width.toFloat(), fieldSize.height + menuMaxHeightPx)
            )
        }
    }

    ExposedDropdownMenuBox(
        modifier = modifier,
        expanded = expanded,
        onExpandedChange = setExpanded
    ) {
        ExposedDropdownMenu(
            modifier = Modifier.heightIn(max = MenuMaxHeight),
            expanded = expanded,
            onDismissRequest = { setExpanded(false) }
        ) {
            filteredSuggestions.forEach { item ->
                DropdownMenuItem(
                    text = { itemContent(item) },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    onClick = {
                        softwareKeyboard?.hide()
                        setExpanded(false)
                        onItemClick(item)
                    }
                )
            }
        }
        TextField(
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth()
                .onSizeChanged(setFieldSize)
                .bringIntoViewRequester(bringIntoViewRequester)
                .onKeyEvent {
                    if ((it.key == Key.Enter || it.key == Key.NumPadEnter) && onPressEnter != null) {
                        onPressEnter.invoke()
                        true
                    } else
                        false
                },
            label = { Text(text = label) },
            value = value.value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = keyboardOptions,
            keyboardActions = KeyboardActions { onPressEnter?.invoke() },
            isError = hasError,
            supportingText = if (hasError)
                { -> Text(text = errorText) }
            else
                null,
            colors = ExposedDropdownMenuDefaults.textFieldColors().copy(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent
            ),
            trailingIcon = {
                val hasClear by remember(value) {
                    derivedStateOf { value.value.isNotEmpty() }
                }
                if (hasClear) {
                    IconButton(
//                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        onClick = { onValueChange("") }
                    ) {
                        Icon(painterResource(Res.drawable.baseline_clear_24), null)
                    }
                }
            }
        )
    }
}
