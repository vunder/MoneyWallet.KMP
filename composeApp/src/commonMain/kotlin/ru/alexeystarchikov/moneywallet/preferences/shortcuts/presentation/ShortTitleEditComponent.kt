package ru.alexeystarchikov.moneywallet.preferences.shortcuts.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_shortcuts_edit_short_title
import moneywallet.composeapp.generated.resources.prefs_shortcuts_edit_short_title_error
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ShortTitleEditComponent(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    TextField(
        modifier = modifier,
        label = { Text(stringResource(Res.string.prefs_shortcuts_edit_short_title)) },
        value = value,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) }
        ),
        isError = value.isEmpty(),
        supportingText = {
            if (value.isEmpty())
                Text(stringResource(Res.string.prefs_shortcuts_edit_short_title_error))
        }
    )
}

//@PreviewLightDark
@Composable
private fun PreviewShortTitleEditComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ShortTitleEditComponent("Short name", {})
    }
}

//@PreviewLightDark
@Composable
private fun PreviewShortTitleEditComponentError() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ShortTitleEditComponent("", {})
    }
}
