package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.presentation.AutoCompleteTextField
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ContactComponent(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suggestions: List<String> = emptyList()
) {
    AutoCompleteTextField(
        modifier = modifier,
        label = stringResource(id = R.string.ContactText),
        value = value,
        onValueChange = onChange,
        suggestions = suggestions,
        onQuery = { value.isNotEmpty() && it.contains(value) },
        onItemClick = onChange,
        itemContent = { Text(it) }
    )
//    TextField(
//        modifier = modifier,
//        label = { Text(stringResource(id = R.string.ContactText)) },
//        value = value,
//        onValueChange = onChange
//    )
}

@PreviewLightDark
@Composable
private fun PreviewContactComponent() {
    AppTheme {
        var text by remember {mutableStateOf("John Smith")}
        ContactComponent(text, {text = it}, suggestions = listOf("aaa","aa","a2","a b", "bbb", "ccc"))
//        ContactComponent("Jack Black", {})
    }
}
