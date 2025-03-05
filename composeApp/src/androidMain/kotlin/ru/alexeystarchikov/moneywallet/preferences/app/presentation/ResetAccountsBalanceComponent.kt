package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.res.stringResource
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable

@Composable
fun ResetAccountsBalanceComponent(
    visibility: State<Boolean>,
    onClick: () -> Unit
) {
    if (visibility.value)
        SettingsClickable(
            icon = { Icon(Icons.Default.ClearAll, null) },
            name = stringResource(id = R.string.prefs_app_balance_reset),
            description = stringResource(id = R.string.prefs_app_balance_reset_description),
            onClick = onClick
        )
}