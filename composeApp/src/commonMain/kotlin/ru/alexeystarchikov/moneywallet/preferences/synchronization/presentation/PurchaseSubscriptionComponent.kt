package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.prefs_sync_buy
import moneywallet.composeapp.generated.resources.prefs_sync_buy_description
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme

@Composable
fun PurchaseSubscriptionComponent(onClick: () -> Unit) {
    SettingsClickable(
        name = stringResource(Res.string.prefs_sync_buy),
        description = stringResource(Res.string.prefs_sync_buy_description),
        onClick = onClick
    )
}

@Preview
@Composable
fun PreviewPurchaseSubscriptionComponent() {
    AppTheme(useDarkTheme = isSystemInDarkTheme()) {
        PurchaseSubscriptionComponent {}
    }
}
