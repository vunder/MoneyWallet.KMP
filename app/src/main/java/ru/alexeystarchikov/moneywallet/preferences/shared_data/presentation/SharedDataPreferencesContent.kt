package ru.alexeystarchikov.moneywallet.preferences.shared_data.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsGroup
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsSwitch
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsText
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SharedDataPreferencesContent() {
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsClickable(name = stringResource(id = R.string.prefs_shared_data_cloud_provider)) {

        }

        SettingsClickable(name = stringResource(id = R.string.prefs_shared_data_cloud_provider_sign_out)) {

        }

        SettingsGroup(
            name = stringResource(id = R.string.prefs_shared_data_settings),
            description = stringResource(id = R.string.prefs_shared_data_configure_description)
        ) {
            SettingsSwitch(
                name = stringResource(id = R.string.prefs_shared_data),
                state = remember { mutableStateOf(false) }) {

            }
            SettingsText(
                name = stringResource(id = R.string.prefs_shared_data_dialog_device_name),
                state = remember { mutableStateOf("") },
                onSave = {}
            )
            SettingsClickable(name = stringResource(id = R.string.prefs_shared_data_dialog_subscribers)) {

            }
            SettingsSwitch(
                name = stringResource(id = R.string.prefs_shared_data_dialog_wifi_only),
                state = remember { mutableStateOf(false) },
                enabled = false,
                description = stringResource(id = if (false) R.string.prefs_shared_data_dialog_wifi_only_on else R.string.prefs_shared_data_dialog_wifi_only_off)
            ) {}
        }
    }
}

@PreviewLightDark
@Composable
private fun PreviewSharedDataPreferencesContent() {
    AppTheme {
        SharedDataPreferencesContent()
    }
}
