package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import ru.alexeystarchikov.moneywallet.main_screen.accounts.domain.orderedBy
import ru.alexeystarchikov.moneywallet.models.Account
import kotlin.uuid.Uuid

/** Accounts widget rules (#79): open accounts in the user's order, at most [LIMIT]; excluded-from-balance muted. */
object DashboardAccounts {
    const val LIMIT = 5

    /** [shown]: first [LIMIT] open accounts; [openCount]: all open accounts (the N of "All (N)"). */
    data class Selection(val shown: List<Account>, val openCount: Int) {
        val hasMore: Boolean get() = openCount > shown.size
    }

    fun select(accounts: List<Account>, order: List<Uuid>): Selection {
        val open = accounts.orderedBy(order).filter { it.isOpen }
        return Selection(open.take(LIMIT), open.size)
    }

    fun isMuted(account: Account): Boolean = !account.isConsiderBalance
}
