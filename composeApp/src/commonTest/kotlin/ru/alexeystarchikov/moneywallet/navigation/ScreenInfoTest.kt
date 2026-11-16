package ru.alexeystarchikov.moneywallet.navigation

import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsRoutes
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import kotlin.test.Test
import kotlin.test.assertEquals

// Screen names must equal the Nav2 route patterns, so analytics dashboards stay continuous
class ScreenInfoTest {
    @Test
    fun `object route is its serial name without arguments`() {
        assertEquals(
            ScreenInfo("account-details-confirm", emptyMap()),
            screenInfo(AccountDetailsRoutes.Confirm)
        )
    }

    @Test
    fun `required arguments are path segments`() {
        assertEquals(
            ScreenInfo("account-details/{accountId}", mapOf("accountId" to "42")),
            screenInfo(AccountDetailsRoutes.Details("42"))
        )
    }

    @Test
    fun `arguments with defaults are query parameters`() {
        assertEquals(
            ScreenInfo(
                "account-interest-setup/{accountId}?day={day}&hour={hour}&minute={minute}",
                mapOf("accountId" to "42", "day" to "5", "hour" to "23", "minute" to "59")
            ),
            screenInfo(AccountDetailsRoutes.InterestSetup("42", day = 5))
        )
    }

    @Test
    fun `null argument is reported as null`() {
        assertEquals(
            ScreenInfo("prefs-transactions?scrollTo={scrollTo}", mapOf("scrollTo" to "null")),
            screenInfo(PrefsRoutes.Transactions())
        )
    }

    @Test
    fun `nullable argument without default is a path segment`() {
        assertEquals(
            "ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes.AccountSelect/{id}",
            screenInfo(TransactionEditRoutes.AccountSelect("a")).route
        )
    }

    @Test
    fun `routes without serial name use the class name`() {
        assertEquals(
            ScreenInfo(
                "ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes.Main?tab={tab}",
                mapOf("tab" to "schedule")
            ),
            screenInfo(MainRoutes.Main(tab = "schedule"))
        )
    }

    @Test
    fun `argument names follow serial names`() {
        val info = screenInfo(
            TransactionEditRoutes.SplitEdit(
                edit = true, splitId = null, categoryId = "c", projectId = null,
                currencyId = null, amount = "1", memo = "m"
            )
        )

        assertEquals(
            "ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes.SplitEdit" +
                    "/{edit}/{splitId}/{cid}/{pid}/{curId}/{a}/{m}",
            info.route
        )
        assertEquals("c", info.arguments["cid"])
        assertEquals("true", info.arguments["edit"])
    }
}
