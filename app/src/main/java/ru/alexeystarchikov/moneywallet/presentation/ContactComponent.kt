package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.currencies.presentation.AutoCompleteTextField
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
        label = stringResource(id = R.string.ContactText),
        value = value,
        onValueChange = onChange,
        suggestions = suggestions.value,
        onQuery = { it.contains(value.value, ignoreCase = true) },
        onItemClick = onChange,
        itemContent = {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 18.sp
            )
        }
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
