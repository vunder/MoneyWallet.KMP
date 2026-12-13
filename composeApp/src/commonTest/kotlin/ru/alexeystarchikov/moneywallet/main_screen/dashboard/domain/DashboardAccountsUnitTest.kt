package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import ru.alexeystarchikov.moneywallet.models.Account
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class DashboardAccountsUnitTest {
    private fun accounts(n: Int) = List(n) { Account(id = Uuid.random(), name = "a$it") }

    private val open = Account(id = Uuid.random(), name = "open")
    private val closed = Account(id = Uuid.random(), name = "closed", isOpen = false)
    private val excluded = Account(id = Uuid.random(), name = "excluded", isConsiderBalance = false)

    @Test
    fun noAccounts() = assertEquals(DashboardAccounts.Selection(emptyList(), 0), DashboardAccounts.select(emptyList(), emptyList()))

    @Test
    fun fiveAccountsShownWithoutAllLink() {
        val all = accounts(5)
        val s = DashboardAccounts.select(all, emptyList())
        assertEquals(all, s.shown)
        assertEquals(false, s.hasMore)
    }

    @Test
    fun sixAccountsCappedAtFiveWithAllLink() {
        val all = accounts(6)
        val s = DashboardAccounts.select(all, emptyList())
        assertEquals(all.take(5), s.shown)
        assertEquals(6, s.openCount)
        assertEquals(true, s.hasMore)
    }

    @Test
    fun closedAccountsExcludedFromShownAndCount() {
        val s = DashboardAccounts.select(accounts(5) + closed, emptyList())
        assertEquals(5, s.openCount)
        assertEquals(false, s.hasMore)
        assertEquals(false, closed in s.shown)
    }

    @Test
    fun keepsUserOrder() = assertEquals(
        listOf(excluded, open),
        DashboardAccounts.select(listOf(open, closed, excluded), listOf(excluded.id, closed.id, open.id)).shown
    )

    @Test
    fun excludedFromBalanceIsMuted() {
        assertEquals(true, DashboardAccounts.isMuted(excluded))
        assertEquals(false, DashboardAccounts.isMuted(open))
    }
}
