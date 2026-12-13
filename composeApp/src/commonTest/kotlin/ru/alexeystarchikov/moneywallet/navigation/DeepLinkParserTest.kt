package ru.alexeystarchikov.moneywallet.navigation

import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsRoutes
import ru.alexeystarchikov.moneywallet.reports.domain.ReportRoutes
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsRoutes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeepLinkParserTest {
    private val id = "0190a7e4-5a6b-7c8d-9e0f-112233445566"

    private fun parse(uri: String) = DeepLinkParser.parse(uri)

    // Editor has a time-dependent default `date`, so it is checked field by field
    private fun parseEditor(uri: String) = assertIs<TransactionEditRoutes.Editor>(parse(uri))

    @Test
    fun `main with tab`() {
        assertEquals(MainRoutes.Main(tab = "schedule"), parse("mwapp://main/schedule"))
    }

    @Test
    fun `main without tab is not matched`() {
        assertNull(parse("mwapp://main"))
        assertNull(parse("mwapp://main/"))
    }

    @Test
    fun `account details`() {
        assertEquals(AccountDetailsRoutes.Details(id), parse("mwapp://account-details/$id"))
    }

    @Test
    fun `transactions list`() {
        assertEquals(TransactionsRoutes.List("Total"), parse("mwapp://transactions-list/Total"))
        assertEquals(TransactionsRoutes.List("MonthIncome"), parse("mwapp://transactions-list/MonthIncome"))
        assertEquals(TransactionsRoutes.List("DayExpense"), parse("mwapp://transactions-list/DayExpense"))
    }

    @Test
    fun `transactions list with unknown review type is not matched`() {
        assertNull(parse("mwapp://transactions-list/Unknown"))
    }

    @Test
    fun `transaction edit without arguments`() {
        val editor = parseEditor("mwapp://transaction-edit")

        assertNull(editor.transaction)
        assertNull(editor.account)
        assertFalse(editor.duplicate)
        assertFalse(editor.schedule)
    }

    @Test
    fun `transaction edit for existing transaction`() {
        assertEquals(id, parseEditor("mwapp://transaction-edit?transaction=$id").transaction)
    }

    @Test
    fun `transaction edit for account`() {
        assertEquals(id, parseEditor("mwapp://transaction-edit?account=$id").account)
    }

    @Test
    fun `transaction edit from shortcut decodes values`() {
        val editor = parseEditor(
            "mwapp://transaction-edit?shortcutId=sc1&receiver=r1&category=c1&project=p1" +
                    "&memo=Coffee%20%26%20cake&amount=%5B1%2C2%5D&account=$id" +
                    "&contact=John%20Doe&tags=a%7Cb"
        )

        assertEquals("sc1", editor.shortcutId)
        assertEquals("r1", editor.receiver)
        assertEquals("c1", editor.category)
        assertEquals("p1", editor.project)
        assertEquals("Coffee & cake", editor.memo)
        assertEquals("[1,2]", editor.amount)
        assertEquals(id, editor.account)
        assertEquals("John Doe", editor.contact)
        assertEquals("a|b", editor.tags)
    }

    @Test
    fun `transaction edit legacy flags`() {
        val editor = parseEditor(
            "mwapp://transaction-edit?transaction=$id&duplicate=true&schedule=true" +
                    "&scheduleRegular=true&editAndExecute=true&qr=t%3D1"
        )

        assertEquals(id, editor.transaction)
        assertTrue(editor.duplicate)
        assertTrue(editor.schedule)
        assertTrue(editor.scheduleRegular)
        assertTrue(editor.editAndExecute)
        assertEquals("t=1", editor.qr)
    }

    // Nav2 never mapped these: the legacy pattern names it `atDate`, which is not a route field
    @Test
    fun `transaction edit ignores date arguments`() {
        val expectedDate = TransactionEditRoutes.Editor().date.substring(0, 10)

        listOf(
            "mwapp://transaction-edit?atDate=2001-01-01",
            "mwapp://transaction-edit?date=2001-01-01T00:00"
        ).forEach { uri ->
            assertEquals(expectedDate, parseEditor(uri).date.substring(0, 10))
        }
    }

    @Test
    fun `transaction edit with invalid flag keeps default`() {
        assertFalse(parseEditor("mwapp://transaction-edit?duplicate=yes").duplicate)
    }

    @Test
    fun `report details`() {
        assertEquals(
            ReportRoutes.ReportScreen("Receivers", "My config"),
            parse("mwapp://report-details/Receivers?configName=My%20config")
        )
        assertEquals(
            ReportRoutes.ReportScreen("Receivers", ""),
            parse("mwapp://report-details/Receivers")
        )
    }

    @Test
    fun `transactions preferences`() {
        assertEquals(
            PrefsRoutes.Transactions(scrollTo = "fns_login_key"),
            parse("mwapp://prefs/transactions_preferences?scrollTo=fns_login_key")
        )
        assertEquals(PrefsRoutes.Transactions(), parse("mwapp://prefs/transactions_preferences"))
    }

    @Test
    fun `database preferences`() {
        assertEquals(
            PrefsRoutes.Database(scrollTo = "backup", notificationId = "5"),
            parse("mwapp://prefs/database_preferences?scrollTo=backup&notificationId=5")
        )
    }

    @Test
    fun `sync preferences`() {
        assertEquals(
            PrefsRoutes.Synchronization(action = "ResetLicense", notificationId = "7"),
            parse("mwapp://prefs/sync_preferences?action=ResetLicense&notificationId=7")
        )
    }

    @Test
    fun `backup and quota errors`() {
        assertEquals(MainRoutes.BackupSignInError, parse("mwapp://backup-sign-in-error"))
        assertEquals(MainRoutes.QuotaError, parse("mwapp://quota-error"))
    }

    @Test
    fun `initial back stack without deep link is the main screen`() {
        assertEquals(listOf(MainRoutes.Main()), DeepLinkParser.initialBackStack(null))
        assertEquals(listOf(MainRoutes.Main()), DeepLinkParser.initialBackStack("SCAN_QR_CODE"))
    }

    @Test
    fun `initial back stack puts the deep link above the main screen`() {
        assertEquals(
            listOf(MainRoutes.Main(), AccountDetailsRoutes.Details(id)),
            DeepLinkParser.initialBackStack("mwapp://account-details/$id")
        )
    }

    @Test
    fun `initial back stack for a main screen link is that screen only`() {
        assertEquals(
            listOf(MainRoutes.Main(tab = "schedule")),
            DeepLinkParser.initialBackStack("mwapp://main/schedule")
        )
    }

    // Like Navigation 2: a deep link started as a new task replaces the task instead of stacking
    @Test
    fun `deep link started in a new task restarts the task`() {
        assertTrue(
            DeepLinkParser.restartsTask("mwapp://account-details/$id", newTask = true, clearTask = false)
        )
    }

    @Test
    fun `task is not restarted twice or for other launches`() {
        val link = "mwapp://account-details/$id"
        assertFalse(DeepLinkParser.restartsTask(link, newTask = true, clearTask = true))
        assertFalse(DeepLinkParser.restartsTask(link, newTask = false, clearTask = false))
        assertFalse(DeepLinkParser.restartsTask(null, newTask = true, clearTask = false))
        assertFalse(DeepLinkParser.restartsTask("SCAN_QR_CODE", newTask = true, clearTask = false))
        assertFalse(DeepLinkParser.restartsTask("mwapp://unknown", newTask = true, clearTask = false))
    }

    @Test
    fun `unknown or malformed uris are not matched`() {
        listOf(
            "",
            "SCAN_QR_CODE",
            "https://example.com/main/schedule",
            "mwapp://",
            "mwapp://oauth.yandex.ru/",
            "mwapp://unknown/path",
            "mwapp://prefs/unknown_preferences",
            "mwapp://account-details/",
            "mwapp://account-details/$id/extra",
        ).forEach { uri ->
            assertNull(parse(uri), "expected no match for '$uri'")
        }
    }
}
