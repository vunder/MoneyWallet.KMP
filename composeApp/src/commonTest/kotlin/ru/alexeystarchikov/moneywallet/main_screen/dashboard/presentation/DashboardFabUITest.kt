package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DashboardFabUITest {
    @Test
    fun `click adds transaction when accounts exist`() = runComposeUiTest {
        var added = 0
        setContent { DashboardFab(hasNoAccounts = false, extended = false, onAddTransaction = { added++ }) }
        onNodeWithTag("dashboard-fab").performClick()
        assertEquals(1, added)
    }

    @Test
    fun `click without accounts does not add transaction`() = runComposeUiTest {
        var added = 0
        setContent { DashboardFab(hasNoAccounts = true, extended = true, onAddTransaction = { added++ }) }
        onNodeWithTag("dashboard-fab").performClick()
        assertEquals(0, added)
    }
}
