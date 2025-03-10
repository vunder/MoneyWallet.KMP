package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AppSettingsAlt
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Schema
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.app.TaskStackBuilder
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.MainActivity
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.persistentMapOf
import ru.alexeystarchikov.moneywallet.preferences.app.application.ApplicationPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.toImmutableMap
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import androidx.core.net.toUri


@Composable
fun ApplicationPreferencesContent(modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()
    val localContext = LocalContext.current
    val viewModel = koinViewModel<ApplicationPreferencesViewModel>()
    val theme = viewModel.theme.collectAsState()
    val systemHasDynamicColors = remember { Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
    val useDynamicColor = viewModel.useDynamicColor.collectAsState()
    val language = viewModel.language.collectAsState()
    val yearlyValues = viewModel.yearlyValues.collectAsState()
    val yearlyValuesMonth = viewModel.yearlyValuesMonth.collectAsState()
    val transactionOperations by viewModel.transactionOperations.collectAsState()
    val extendedPreferences = viewModel.extendedPreferences.collectAsState()

    Column(modifier = modifier.fillMaxSize().verticalScroll(scrollState)) {
        ThemeComponent(
            value = theme,
            onChange = {
                viewModel.setTheme(it)
                // Recreating app main activity when changing theme
                TaskStackBuilder.create(localContext)
                    .addNextIntent(Intent(localContext, MainActivity::class.java))
                    .addNextIntent((localContext as Activity).intent)
                    .startActivities()
            }
        )

        if (systemHasDynamicColors) {
            SettingsSwitch(
                icon = Icons.Default.ColorLens,
                name = stringResource(id = R.string.prefs_app_use_dynamic_color),
                state = useDynamicColor,
                onClick = {
                    viewModel.setUseDynamicColor(!useDynamicColor.value)
                    // Recreating app main activity when changing theme
                    TaskStackBuilder.create(localContext)
                        .addNextIntent(Intent(localContext, MainActivity::class.java))
                        .addNextIntent((localContext as Activity).intent)
                        .startActivities()
                }
            )
        }

        LanguageComponent(
            value = language,
            onChange = {
                viewModel.setLanguage(it)
                // Just restarting activity when changing language
                TaskStackBuilder.create(localContext)
                    .addNextIntent(Intent(localContext, MainActivity::class.java))
                    .addNextIntent((localContext as Activity).intent)
                    .startActivities()
            }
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

        PrefsDivider()

        ExtendedPreferencesComponent(
            value = extendedPreferences,
            onChange = viewModel::setExtendedPreferences
        )

        GetAppLogsComponent(
            visibility = extendedPreferences,
            onClick = {
                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    val subject =
                        String.format("#MoneyWallet %s log info", BuildConfig.VERSION_NAME)
                    val body = buildString(500) {
                        append("App ").appendLine(BuildConfig.VERSION_NAME)
                        append("Android ").append(Build.VERSION.RELEASE).append(" SDK")
                            .appendLine(Build.VERSION.SDK_INT)
                        appendLine("${Build.MANUFACTURER}, ${Build.MODEL} Platform ${BuildConfig.FLAVOR} ")
                        append("Flavor=").appendLine(BuildConfig.FLAVOR)
                        append("DB_VERSION=").appendLine(DB_VERSION)
//                database.openHelper.readableDatabase.query("SELECT Date, VersionMajor, VersionMinor, AndroidVersion  FROM Version ORDER BY VersionMajor DESC, VersionMinor DESC, AndroidVersion DESC")
//                    .use { cursor ->
//                        if (cursor.moveToNext()) {
//                                append("Last DB update: ")
//                                append("Date=").append(cursor.getString(0)).append(", ")
//                                append("VersionMajor=").append(cursor.getInt(1)).append(", ")
//                                append("VersionMinor=").append(cursor.getInt(2)).append(", ")
//                                append("AndroidVersion=").appendLine(cursor.getInt(3))
//                        }
//                    }

                        appendLine()


                        //write log to file
                        val pid = Process.myPid()
                        appendLine("Current PID=$pid").appendLine()
                        try {
                            val command = String.format("logcat -d -v threadtime *:*")
                            val process = Runtime.getRuntime().exec(command)

                            val reader = BufferedReader(InputStreamReader(process.inputStream))
                            var currentLine: String?
                            while ((reader.readLine().also { currentLine = it }) != null) {
//                                if (currentLine!!.contains(pid.toString())) {
                                appendLine(currentLine)
//                                }
                            }

                            //Runtime.getRuntime().exec("logcat -d -v time -f "+file.getAbsolutePath());
                        } catch (e: IOException) {
                            append(e.toString())
                        }


                        //clear the log
                        try {
                            Runtime.getRuntime().exec("logcat -c")
                        } catch (_: IOException) {
                        }
                    }

                    data = "mailto:".toUri()

                    putExtra(Intent.EXTRA_EMAIL, arrayOf("support@money-wallet.net"))
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                localContext.startActivity(Intent.createChooser(emailIntent, "Send email..."))
            }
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
                        message = localContext.getString(R.string.prefs_app_dashboard_reset_completed),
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
                        message = localContext.getString(R.string.prefs_app_balance_reset_completed),
                        withDismissAction = true
                    )
                }
            }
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
        icon = { Icon(Icons.Default.Schema, null) },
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
    val values = stringArrayResource(id = R.array.prefs_app_language_values)
    val names = stringArrayResource(id = R.array.prefs_app_language_names)

    SettingsSelector(
        icon = { Icon(Icons.Default.Language, null) },
        name = stringResource(id = R.string.prefs_app_language),
        description = stringResource(
            id = R.string.prefs_app_language_description,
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
        name = stringResource(id = R.string.prefs_app_show_yearly_values_on_dashboard),
        description = stringResource(id = R.string.prefs_app_show_yearly_values_on_dashboard_description),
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
        val calendar = Calendar.getInstance(Locale.getDefault()).apply {
            resetTime()
        }
        val sdf = SimpleDateFormat("LLLL", Locale.getDefault())
        (0..11).associateWith {
            calendar[Calendar.MONTH] = it
            sdf.format(calendar.time)
        }.toImmutableMap()
    }
    SettingsSelector(
        name = stringResource(id = R.string.prefs_app_yearly_values_on_dashboard_month),
        description = stringResource(
            id = R.string.prefs_app_yearly_values_on_dashboard_month_description,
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
        Icons.Default.AppSettingsAlt,
        name = stringResource(id = R.string.prefs_app_extended_preferences),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@PreviewLightDark
@Composable
private fun PreviewThemeComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ThemeComponent(
            value = remember { mutableStateOf(Theme.System) },
            onChange = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewLanguageComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        LanguageComponent(
            value = remember { mutableStateOf("ru-RU") },
            onChange = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewYearlyDashboardValuesComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        YearlyDashboardValuesComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewYearlyDashboardValuesMonthComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        YearlyDashboardValuesMonthComponent(
            value = remember { mutableIntStateOf(0) },
            onChange = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun PreviewExtendedPreferencesComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        ExtendedPreferencesComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}
