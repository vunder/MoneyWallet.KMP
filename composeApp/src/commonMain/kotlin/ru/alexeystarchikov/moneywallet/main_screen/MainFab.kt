package ru.alexeystarchikov.moneywallet.main_screen

import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.baseline_add_24
import org.jetbrains.compose.resources.painterResource
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog

/**
 * "Add" FAB of a main tab. Placed by the navigation suite: bottom-end with the bottom bar,
 * in the rail on medium+ windows. [extended] (icon + text) is for desktop only.
 * With [requiresAccount] and no accounts, shows the no-accounts dialog instead of [onClick].
 */
@Composable
fun MainFab(
    text: String,
    extended: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    requiresAccount: Boolean = false,
    hasNoAccounts: Boolean = false
) {
    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        NoAccountsDialog { noAccountsDialog = false }
    }
    val click = { if (requiresAccount && hasNoAccounts) noAccountsDialog = true else onClick() }
    if (extended) {
        ExtendedFloatingActionButton(
            modifier = modifier.testTag("main-fab"),
            onClick = click,
            icon = { Icon(painterResource(Res.drawable.baseline_add_24), null) },
            text = { Text(text) }
        )
    } else {
        FloatingActionButton(modifier = modifier.testTag("main-fab"), onClick = click) {
            Icon(painterResource(Res.drawable.baseline_add_24), text)
        }
    }
}
