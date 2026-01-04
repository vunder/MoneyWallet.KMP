package ru.alexeystarchikov.moneywallet.preferences.app.presentation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_clear_all_24
import moneywallet.composeapp.generated.resources.prefs_app_balance_reset
import moneywallet.composeapp.generated.resources.prefs_app_balance_reset_description
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable

@Composable
fun ResetAccountsBalanceComponent(
    visibility: State<Boolean>,
    onClick: () -> Unit
) {
    if (visibility.value)
        SettingsClickable(
            icon = { Icon(painterResource(Res.drawable.baseline_clear_all_24), null) },
            name = stringResource(Res.string.prefs_app_balance_reset),
            description = stringResource(Res.string.prefs_app_balance_reset_description),
            onClick = onClick
        )
}
