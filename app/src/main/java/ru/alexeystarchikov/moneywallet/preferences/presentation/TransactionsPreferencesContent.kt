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
import kotlinx.collections.immutable.toPersistentMap
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.application.TransactionsPreferencesViewModel
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.PrefsDivider
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSelector
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun TransactionsPreferencesContent() {
    val viewModel = hiltViewModel<TransactionsPreferencesViewModel>()
    val preserveDecimals = viewModel.preserveDecimals.collectAsState()
    val showTime = viewModel.showTime.collectAsState()
    val dateFormat = viewModel.dateFormat.collectAsState()
    val transactionAutoFill = viewModel.transactionAutoFill.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        PreserveDecimalsComponent(
            value = preserveDecimals,
            onChange = viewModel::setPreserveDecimals
        )

        PrefsDivider()

        SettingsGroup(name = stringResource(id = R.string.prefs_trn_view_category)) {
            ShowTimeComponent(
                value = showTime,
                onChange = viewModel::setShowTime
            )

            DateFormatComponent(
                value = dateFormat,
                onChange = viewModel::setDateFormat
            )
        }

        PrefsDivider()

        SettingsGroup(name = stringResource(id = R.string.prefs_trn_editing_category)) {
            AutoFillTransactionComponent(
                value = transactionAutoFill,
                onChange = viewModel::setTransactionAutoFill
            )
        }
    }
}

@Composable
fun PreserveDecimalsComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_trn_preserve_decimals),
        description = stringResource(id = R.string.prefs_trn_preserve_decimals_summary),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun ShowTimeComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    SettingsSwitch(
        name = stringResource(id = R.string.prefs_trn_view_show_time),
        description = stringResource(id = R.string.prefs_trn_view_show_time_description),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Composable
fun DateFormatComponent(
    value: State<String>,
    onChange: (String) -> Unit
) {
    val values = listOf("dd/MM", "d/M", "MM/dd", "M/d")
    val names = stringArrayResource(id = R.array.prefs_trn_view_date_format_titles)

    SettingsSelector(
        name = stringResource(id = R.string.prefs_trn_view_date_format),
        description = names[values.indexOf(value.value).coerceAtLeast(0)],
        state = value,
        items = values
            .mapIndexed { index, s -> Pair(s, names[index]) }
            .associate { it }
            .toPersistentMap(),
        onSave = onChange
    )
}

@Composable
fun AutoFillTransactionComponent(
    value: State<Boolean>,
    onChange: (Boolean) -> Unit
) {
    val values = listOf("dd/MM", "d/M", "MM/dd", "M/d")
    val names = stringArrayResource(id = R.array.prefs_trn_view_date_format_titles)

    SettingsSwitch(
        name = stringResource(id = R.string.prefs_trn_auto_fill_transaction),
        description = stringResource(id = R.string.prefs_trn_auto_fill_transaction_summary),
        state = value,
        onClick = { onChange(!value.value) }
    )
}

@Preview
@Composable
private fun PreviewPreserveDecimalsComponent() {
    AppTheme {
        PreserveDecimalsComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewShowTimeComponent() {
    AppTheme {
        ShowTimeComponent(
            value = remember { mutableStateOf(false) },
            onChange = {}
        )
    }
}

@Preview
@Composable
private fun PreviewDateFormatComponent() {
    AppTheme {
        DateFormatComponent(
            value = remember { mutableStateOf("d/M") },
            onChange = {}
        )
    }
}

@Preview
@Composable
fun PreviewAutoFillTransactionComponent() {
    AppTheme {
        AutoFillTransactionComponent(
            value = remember { mutableStateOf(true) },
            onChange = {}
        )
    }
}