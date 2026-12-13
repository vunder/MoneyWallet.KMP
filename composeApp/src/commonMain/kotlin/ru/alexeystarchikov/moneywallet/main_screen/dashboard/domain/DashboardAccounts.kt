package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.orderedBy
import ru.alexeystarchikov.moneywallet.models.Account
import kotlin.uuid.Uuid

/** Accounts widget rules (#79): open accounts only, in the user's order; excluded-from-balance muted. */
object DashboardAccounts {
    fun select(accounts: List<Account>, order: List<Uuid>): List<Account> =
        accounts.orderedBy(order).filter { it.isOpen }

    fun isMuted(account: Account): Boolean = !account.isConsiderBalance
}
