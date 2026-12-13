package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import ru.alexeystarchikov.moneywallet.models.Account
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class DashboardAccountsUnitTest {
    private val open = Account(id = Uuid.random(), name = "open")
    private val closed = Account(id = Uuid.random(), name = "closed", isOpen = false)
    private val excluded = Account(id = Uuid.random(), name = "excluded", isConsiderBalance = false)

    @Test
    fun onlyOpenAccounts() = assertEquals(
        listOf(open, excluded),
        DashboardAccounts.select(listOf(open, closed, excluded), emptyList())
    )

    @Test
    fun keepsUserOrder() = assertEquals(
        listOf(excluded, open),
        DashboardAccounts.select(listOf(open, closed, excluded), listOf(excluded.id, closed.id, open.id))
    )

    @Test
    fun excludedFromBalanceIsMuted() {
        assertEquals(true, DashboardAccounts.isMuted(excluded))
        assertEquals(false, DashboardAccounts.isMuted(open))
    }
}
