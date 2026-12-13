package ru.alexeystarchikov.moneywallet.main_screen.accounts.domain

import ru.alexeystarchikov.moneywallet.models.Account
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class AccountsOrderUnitTest {
    private val a = Account(id = Uuid.random(), name = "a")
    private val b = Account(id = Uuid.random(), name = "b")
    private val c = Account(id = Uuid.random(), name = "c")

    @Test
    fun emptyOrderKeepsSourceOrder() = assertEquals(listOf(a, b, c), listOf(a, b, c).orderedBy(emptyList()))

    @Test
    fun followsUserOrder() = assertEquals(listOf(c, a, b), listOf(a, b, c).orderedBy(listOf(c.id, a.id, b.id)))

    @Test
    fun unknownIdsAreIgnoredAndUnlistedAccountsKeepTheirPlace() =
        assertEquals(listOf(b, a, c), listOf(a, b, c).orderedBy(listOf(Uuid.random(), a.id)))
}
