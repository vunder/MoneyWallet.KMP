package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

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
import moneywallet.composeapp.generated.resources.dashboard_add_transaction
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.presentation.dialogs.NoAccountsDialog

/**
 * Dashboard "add transaction" FAB. Placed by the navigation suite: bottom-end with the bottom bar,
 * in the rail on medium+ windows. [extended] (icon + text) is for desktop only.
 */
@Composable
fun DashboardFab(
    hasNoAccounts: Boolean,
    extended: Boolean,
    onAddTransaction: () -> Unit
) {
    var noAccountsDialog by remember { mutableStateOf(false) }
    if (noAccountsDialog) {
        NoAccountsDialog { noAccountsDialog = false }
    }
    val onClick = { if (hasNoAccounts) noAccountsDialog = true else onAddTransaction() }
    val text = stringResource(Res.string.dashboard_add_transaction)
    if (extended) {
        ExtendedFloatingActionButton(
            modifier = Modifier.testTag("dashboard-fab"),
            onClick = onClick,
            icon = { Icon(painterResource(Res.drawable.baseline_add_24), null) },
            text = { Text(text) }
        )
    } else {
        FloatingActionButton(modifier = Modifier.testTag("dashboard-fab"), onClick = onClick) {
            Icon(painterResource(Res.drawable.baseline_add_24), text)
        }
    }
}
