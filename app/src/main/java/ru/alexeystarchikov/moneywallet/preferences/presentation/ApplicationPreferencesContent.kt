package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.collections.immutable.persistentMapOf
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.preferences.application.ApplicationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ApplicationPreferencesContent() {
    val viewModel = hiltViewModel<ApplicationPreferencesViewModel>()
    val value = viewModel.theme.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        ThemeComponent(
            value = value,
            onChange = viewModel::setTheme
        )
    }
}

@Composable
fun ThemeComponent(
    value: State<Theme>,
    onChange: (Theme) -> Unit
) {
    val names = stringArrayResource(id = R.array.prefs_app_theme_names)
    Column(modifier = Modifier.fillMaxSize()) {
        SettingsSelector(
            name = stringResource(id = R.string.prefs_app_theme),
            description = stringResource(
                id = R.string.prefs_app_theme_description,
                names[value.value.ordinal]
            ),
            state = value,
            items = persistentMapOf(
                Theme.System to names[0],
                Theme.Light to names[1],
                Theme.Dark to names[2]
            ),
            onSave = onChange
        )
    }
}

@Preview
@Composable
private fun PreviewThemeComponent() {
    AppTheme {
        ThemeComponent(
            value = remember { mutableStateOf(Theme.System) },
            onChange = {}
        )
    }
}
