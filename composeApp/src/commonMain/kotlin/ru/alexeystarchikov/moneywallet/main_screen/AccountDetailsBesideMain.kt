package ru.alexeystarchikov.moneywallet.main_screen

import androidx.navigation3.runtime.NavKey
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsRoutes
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountRoutes
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import kotlin.uuid.Uuid

/**
 * Whether account details, the account editor or the group editor is shown next to the main screen: it is right above
 * the main screen in [backStack] and the window has [twoPanes] (see `ACCOUNTS_PANES`).
 */
internal fun accountDetailsBesideMain(backStack: List<NavKey>, twoPanes: Boolean): Boolean =
    twoPanes &&
        backStack.firstOrNull() is MainRoutes.Main &&
        backStack.getOrNull(1).let { it is AccountDetailsRoutes.Details || it is AccountRoutes }

/** The account whose details or editor is shown next to the main screen (see [accountDetailsBesideMain]), if any */
internal fun openAccountBesideMain(backStack: List<NavKey>, twoPanes: Boolean): Uuid? {
    if (!accountDetailsBesideMain(backStack, twoPanes)) return null
    return when (val route = backStack[1]) {
        is AccountDetailsRoutes.Details -> route.accountId.toUUID()
        is AccountRoutes.Edit -> route.accountId.toUUID()
        else -> null
    }
}
