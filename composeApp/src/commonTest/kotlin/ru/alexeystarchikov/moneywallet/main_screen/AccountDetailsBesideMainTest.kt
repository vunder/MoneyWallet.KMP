package ru.alexeystarchikov.moneywallet.main_screen

import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsRoutes
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsRoutes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class AccountDetailsBesideMainTest {
    private val details = AccountDetailsRoutes.Details("42")

    @Test
    fun `details right above the main screen in two panes is beside it`() {
        assertTrue(accountDetailsBesideMain(listOf(MainRoutes.Main(), details), twoPanes = true))
    }

    @Test
    fun `details opened over the split is still beside the main screen`() {
        assertTrue(
            accountDetailsBesideMain(listOf(MainRoutes.Main(), details, AccountDetailsRoutes.Confirm), twoPanes = true)
        )
    }

    @Test
    fun `account editor right above the main screen is beside it`() {
        assertTrue(accountDetailsBesideMain(listOf(MainRoutes.Main(), AccountRoutes.Edit("")), twoPanes = true))
    }

    @Test
    fun `group editor right above the main screen is beside it`() {
        assertTrue(accountDetailsBesideMain(listOf(MainRoutes.Main(), AccountRoutes.EditGroup("")), twoPanes = true))
    }

    @Test
    fun `single pane never shows details beside the main screen`() {
        assertFalse(accountDetailsBesideMain(listOf(MainRoutes.Main(), details), twoPanes = false))
    }

    @Test
    fun `main screen alone has no details beside it`() {
        assertFalse(accountDetailsBesideMain(listOf(MainRoutes.Main()), twoPanes = true))
    }

    @Test
    fun `details above another screen is not beside the main screen`() {
        assertFalse(
            accountDetailsBesideMain(listOf(MainRoutes.Main(), PrefsRoutes.List, details), twoPanes = true)
        )
    }

    @Test
    fun `account of the details or editor beside the main screen is the open one`() {
        val id = Uuid.random()
        val stacks = listOf(
            listOf(MainRoutes.Main(), AccountDetailsRoutes.Details(id)),
            listOf(MainRoutes.Main(), AccountDetailsRoutes.Details(id), AccountDetailsRoutes.Confirm),
            listOf(MainRoutes.Main(), AccountRoutes.Edit(id))
        )
        stacks.forEach { assertEquals(id, openAccountBesideMain(it, twoPanes = true)) }
    }

    @Test
    fun `no account is open beside the main screen in a single pane or next to the group editor`() {
        val id = Uuid.random()
        assertNull(openAccountBesideMain(listOf(MainRoutes.Main(), AccountDetailsRoutes.Details(id)), twoPanes = false))
        assertNull(openAccountBesideMain(listOf(MainRoutes.Main(), AccountRoutes.EditGroup(id)), twoPanes = true))
        assertNull(openAccountBesideMain(listOf(MainRoutes.Main()), twoPanes = true))
    }
}
