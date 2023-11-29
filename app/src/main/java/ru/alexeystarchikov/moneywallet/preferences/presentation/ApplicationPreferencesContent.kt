package ru.alexeystarchikov.moneywallet.preferences.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.preferences.application.ApplicationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun ApplicationPreferencesContent() {
    val viewModel = hiltViewModel<ApplicationPreferencesViewModel>()
    val theme = viewModel.theme.collectAsState()
    val language = viewModel.language.collectAsState()
    val yearlyValues = viewModel.yearlyValues.collectAsState()
    val extendedPreferences = viewModel.extendedPreferences.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        ThemeComponent(
            value = theme,
            onChange = viewModel::setTheme
        )

        LanguageComponent(
            value = language,
            onChange = viewModel::setLanguage
        )

        YearlyDashboardValuesComponent(
            value = yearlyValues,
            onChange = viewModel::setYearlyValues
        )

        Spacer(modifier = Modifier.size(8.dp))
        Divider(modifier = Modifier.fillMaxWidth())

        ExtendedPreferencesComponent(
            value = extendedPreferences,
            onChange = viewModel::setExtendedPreferences
        )
    }
}

@Composable
fun ThemeComponent(
    value: State<Theme>,
    onChange: (Theme) -> Unit
) {
    val names = stringArrayResource(id = R.array.prefs_app_theme_names)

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

@Composable
fun LanguageComponent(
    value: State<String>,
    onChange: (String) -> Unit
) {
    val values = listOf("System", "en-US", "cs-CZ", "ru-RU")
    val names = stringArrayResource(id = R.array.prefs_app_language_names)

    SettingsSelector(
        name = stringResource(id = R.string.prefs_app_language),
        description = stringResource(
            id = R.string.prefs_app_language_description,
            names[values.indexOf(value.value).coerceAtLeast(0)]
        ),
        state = value,
        items = values
            .mapIndexed { index, s -> Pair(s, names[index]) }
            .associate { it }
            .toPersistentMap(),
        onSave = onChange
    )
}

@Composable
fun YearlyDashboardValuesComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_app_show_yearly_values_on_dashboard),
        description = stringResource(id = R.string.prefs_app_show_yearly_values_on_dashboard_description),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ExtendedPreferencesComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        icon = { Icon(painterResource(id = R.drawable.baseline_app_settings_alt_24), null) },
        name = stringResource(id = R.string.prefs_app_extended_preferences),
        state = value,
        onClick = { onChange(!value.value) }
    )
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

@Preview
@Composable
private fun PreviewLanguageComponent() {
    AppTheme {
        LanguageComponent(
            value = remember { mutableStateOf("ru-RU") },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewYearlyDashboardValuesComponent() {
    AppTheme {
        YearlyDashboardValuesComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewExtendedPreferencesComponent() {
    AppTheme {
        ExtendedPreferencesComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}
