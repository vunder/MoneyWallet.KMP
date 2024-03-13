package ru.alexeystarchikov.moneywallet.preferences.shared_data.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun SharedDataSubscribersComponent() {
    SettingsClickable(name = stringResource(id = R.string.prefs_shared_data_dialog_subscribers)) {

    }
}

@Preview
@Composable
private fun PreviewSharedDataSubscribersComponent() {
    AppTheme {
        SharedDataSubscribersComponent()
    }
}
