package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_app_settings_alt_24
import moneywallet.composeapp.generated.resources.baseline_color_lens_24
import moneywallet.composeapp.generated.resources.baseline_language_24
import moneywallet.composeapp.generated.resources.baseline_schema_24
import moneywallet.composeapp.generated.resources.prefs_app_balance_reset_completed
import moneywallet.composeapp.generated.resources.prefs_app_dashboard_reset_completed
import moneywallet.composeapp.generated.resources.prefs_app_extended_preferences
import moneywallet.composeapp.generated.resources.prefs_app_language
import moneywallet.composeapp.generated.resources.prefs_app_list_detail
import moneywallet.composeapp.generated.resources.prefs_app_list_detail_description
import moneywallet.composeapp.generated.resources.prefs_app_language_description
import moneywallet.composeapp.generated.resources.prefs_app_language_names
import moneywallet.composeapp.generated.resources.prefs_app_language_values
import moneywallet.composeapp.generated.resources.prefs_app_show_yearly_values_on_dashboard
import moneywallet.composeapp.generated.resources.prefs_app_show_yearly_values_on_dashboard_description
import moneywallet.composeapp.generated.resources.prefs_app_theme
import moneywallet.composeapp.generated.resources.prefs_app_theme_description
import moneywallet.composeapp.generated.resources.prefs_app_theme_names
import moneywallet.composeapp.generated.resources.prefs_app_use_dynamic_color
import moneywallet.composeapp.generated.resources.prefs_app_yearly_values_on_dashboard_month
import moneywallet.composeapp.generated.resources.prefs_app_yearly_values_on_dashboard_month_description
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.persistentMapOf
import ru.alexeystarchikov.moneywallet.preferences.app.application.ApplicationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableMap


@Composable
fun ApplicationPreferencesContent(modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()
    val viewModel = koinViewModel<ApplicationPreferencesViewModel>()
    val theme = viewModel.theme.collectAsState()
    val systemHasDynamicColors = remember { viewModel.hasDynamicColorsSupport }
    val useDynamicColor = viewModel.useDynamicColor.collectAsState()
    val language = viewModel.language.collectAsState()
    val yearlyValues = viewModel.yearlyValues.collectAsState()
    val yearlyValuesMonth = viewModel.yearlyValuesMonth.collectAsState()
    val transactionOperations by viewModel.transactionOperations.collectAsState()
    val extendedPreferences = viewModel.extendedPreferences.collectAsState()
    val listDetail = viewModel.listDetail.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        ThemeComponent(
            value = theme,
            onChange = viewModel::setTheme
        )

        if (systemHasDynamicColors) {
            SettingsSwitch(
                iconResId = Res.drawable.baseline_color_lens_24,
                name = stringResource(Res.string.prefs_app_use_dynamic_color),
                state = useDynamicColor,
                onClick = {
                    viewModel.setUseDynamicColor(!useDynamicColor.value)
                }
            )
        }

        LanguageComponent(
            value = language,
            onChange = viewModel::setLanguage
        )

        YearlyDashboardValuesComponent(
            value = yearlyValues,
            onChange = viewModel::setYearlyValues
        )

        AnimatedVisibility(visible = yearlyValues.value) {
            YearlyDashboardValuesMonthComponent(
                value = yearlyValuesMonth,
                onChange = viewModel::setYearlyValuesMonth
            )
        }

        TransactionOperationsComponent(
            value = transactionOperations,
            onChange = viewModel::setTransactionOperations
        )

        SettingsSwitch(
            name = stringResource(Res.string.prefs_app_list_detail),
            description = stringResource(Res.string.prefs_app_list_detail_description),
            state = listDetail,
            onClick = { viewModel.setListDetail(!listDetail.value) }
        )

        PrefsDivider()

        ExtendedPreferencesComponent(
            value = extendedPreferences,
            onChange = viewModel::setExtendedPreferences
        )

        val coroutineScope = rememberCoroutineScope()
        val snackBar = LocalSnackbarHostState.current
        ResetDashboardValuesComponent(
            visibility = extendedPreferences,
            onClick = {
                viewModel.resetDashboard()
                snackBar.currentSnackbarData?.dismiss()
                coroutineScope.launch {
                    snackBar.showSnackbar(
                        message = getString(Res.string.prefs_app_dashboard_reset_completed),
                        withDismissAction = true
                    )
                }
            }
        )
        ResetAccountsBalanceComponent(
            visibility = extendedPreferences,
            onClick = {
                viewModel.resetAccountsBalance()
                snackBar.currentSnackbarData?.dismiss()
                coroutineScope.launch {
                    snackBar.showSnackbar(
                        message = getString(Res.string.prefs_app_balance_reset_completed),
                        withDismissAction = true
                    )
                }
            }
        )
//        Spacer(Modifier.size(16.dp))
//        GetAppLogsComponent(
//            visibility = extendedPreferences,
//            onClick = viewModel::sendEmailWithLogs
//        )
    }
}

@Composable
fun ThemeComponent(
    value: State<Theme>,
    onChange: (Theme) -> Unit
) {
    val names = stringArrayResource(Res.array.prefs_app_theme_names)

    SettingsSelector(
        icon = { Icon(painterResource(Res.drawable.baseline_schema_24), null) },
        name = stringResource(Res.string.prefs_app_theme),
        description = stringResource(
            Res.string.prefs_app_theme_description,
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
    val values = stringArrayResource(Res.array.prefs_app_language_values)
    val names = stringArrayResource(Res.array.prefs_app_language_names)

    SettingsSelector(
        icon = { Icon(painterResource(Res.drawable.baseline_language_24), null) },
        name = stringResource(Res.string.prefs_app_language),
        description = stringResource(
            Res.string.prefs_app_language_description,
            names[values.indexOf(value.value).coerceAtLeast(0)]
        ),
        state = value,
        items = values
            .mapIndexed { index, s -> Pair(s, names[index]) }
            .associate { it }
            .toImmutableMap(),
        onSave = onChange
    )
}

@Composable
fun YearlyDashboardValuesComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(Res.string.prefs_app_show_yearly_values_on_dashboard),
        description = stringResource(Res.string.prefs_app_show_yearly_values_on_dashboard_description),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun YearlyDashboardValuesMonthComponent(
    value: State<Int>,
    onChange: (Int) -> Unit
) {
    val items = remember {
        currentPlatform.getMonthNames()
            .withIndex()
            .associate { it.index to it.value }
            .toImmutableMap()
    }
    SettingsSelector(
        name = stringResource(Res.string.prefs_app_yearly_values_on_dashboard_month),
        description = stringResource(
            Res.string.prefs_app_yearly_values_on_dashboard_month_description,
            items[value.value] ?: ""
        ),
        state = value,
        items = items,
        onSave = onChange
    )
}

@Composable
fun ExtendedPreferencesComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        Res.drawable.baseline_app_settings_alt_24,
        name = stringResource(Res.string.prefs_app_extended_preferences),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Preview
@Composable
private fun PreviewThemeComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ThemeComponent(
            value = remember { mutableStateOf(Theme.System) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewLanguageComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        LanguageComponent(
            value = remember { mutableStateOf("ru-RU") },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewYearlyDashboardValuesComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        YearlyDashboardValuesComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewYearlyDashboardValuesMonthComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        YearlyDashboardValuesMonthComponent(
            value = remember { mutableIntStateOf(0) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewExtendedPreferencesComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ExtendedPreferencesComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}
