package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_shortcuts_edit_long_title
import moneywallet.composeapp.generated.resources.prefs_shortcuts_edit_long_title_error
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun LongTitleEditComponent(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        modifier = modifier,
        label = { Text(stringResource(Res.string.prefs_shortcuts_edit_long_title)) },
        value = value,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        isError = value.isEmpty(),
        supportingText = {
            if (value.isEmpty())
                Text(stringResource(Res.string.prefs_shortcuts_edit_long_title_error))
        }
    )
}

//@PreviewLightDark
@Composable
private fun PreviewShortTitleEditComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        LongTitleEditComponent("", {})
    }
}
