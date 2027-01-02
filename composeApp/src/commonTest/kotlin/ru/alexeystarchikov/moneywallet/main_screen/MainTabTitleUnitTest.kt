package ru.alexeystarchikov.moneywallet.main_screen

import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.title_accounts
import moneywallet.composeapp.generated.resources.title_budgets
import moneywallet.composeapp.generated.resources.title_review
import moneywallet.composeapp.generated.resources.title_schedule
import kotlin.test.Test
import kotlin.test.assertEquals

class MainTabTitleUnitTest {

    @Test
    fun everyTabHasItsOwnTitle() {
        assertEquals(
            listOf(
                Res.string.title_review,
                Res.string.title_accounts,
                Res.string.title_schedule,
                Res.string.title_budgets
            ),
            (0..3).map(::mainTabTitle)
        )
    }
}
