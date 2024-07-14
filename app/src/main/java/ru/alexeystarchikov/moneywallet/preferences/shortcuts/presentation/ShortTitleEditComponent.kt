package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ShortTitleEditComponent(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        modifier = modifier,
        label = { Text(stringResource(id = R.string.prefs_shortcuts_edit_short_title)) },
        value = value,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        isError = value.isEmpty(),
        supportingText = {
            if (value.isEmpty())
                Text(stringResource(id = R.string.prefs_shortcuts_edit_short_title_error))
        }
    )
}

@PreviewLightDark
@Composable
private fun PreviewShortTitleEditComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ShortTitleEditComponent("Short name", {})
    }
}

@PreviewLightDark
@Composable
private fun PreviewShortTitleEditComponentError() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ShortTitleEditComponent("", {})
    }
}
