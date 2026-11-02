package ru.alexeystarchikov.moneywallet.preferences.synchronization.presentation

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_delete_24
import moneywallet.composeapp.generated.resources.prefs_sync_erase
import moneywallet.composeapp.generated.resources.prefs_sync_erase_url
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.preferences.presentation.components.SettingsClickable

@Composable
fun EraseComponent() {
    val uriHandler = LocalUriHandler.current
    val url = stringResource(Res.string.prefs_sync_erase_url)
    SettingsClickable(
        name = stringResource(Res.string.prefs_sync_erase),
        icon = { Icon(painterResource(Res.drawable.baseline_delete_24), null) },
        onClick = { uriHandler.openUri(url) }
    )
}
