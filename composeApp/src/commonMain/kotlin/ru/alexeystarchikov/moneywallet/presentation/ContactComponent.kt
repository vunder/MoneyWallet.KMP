package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import moneywallet.composeapp.generated.resources.ContactText
import moneywallet.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.persistentListOf
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ContactComponent(
    value: State<String>,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    suggestions: State<ImmutableList<String>>
) {
    AutoCompleteTextField(
        modifier = modifier,
        label = stringResource(Res.string.ContactText),
        value = value,
        onValueChange = onChange,
        suggestions = suggestions.value,
        onQuery = { !value.value.isBlank() && it.contains(value.value, ignoreCase = true) },
        onItemClick = onChange,
        itemContent = {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyLarge,
                softWrap = false
            )
        }
    )
}

@Preview
@Composable
private fun PreviewContactComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ContactComponent(
            remember { mutableStateOf("John Smith") },
            {},
            suggestions = remember {
                mutableStateOf(
                    persistentListOf(
                        "aaa",
                        "aa",
                        "a2",
                        "a b",
                        "bbb",
                        "ccc"
                    )
                )
            }
        )
    }
}
