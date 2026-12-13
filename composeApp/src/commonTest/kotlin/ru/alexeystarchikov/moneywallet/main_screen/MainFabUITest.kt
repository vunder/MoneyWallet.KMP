package ru.alexeystarchikov.moneywallet.main_screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class MainFabUITest {
    @Test
    fun `click runs action when accounts exist`() = runComposeUiTest {
        var clicks = 0
        setContent { MainFab(text = "Add", extended = false, onClick = { clicks++ }, requiresAccount = true) }
        onNodeWithTag("main-fab").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `click without accounts does not run action when account is required`() = runComposeUiTest {
        var clicks = 0
        setContent {
            MainFab(text = "Add", extended = false, onClick = { clicks++ }, requiresAccount = true, hasNoAccounts = true)
        }
        onNodeWithTag("main-fab").performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun `click without accounts runs action when account is not required`() = runComposeUiTest {
        var clicks = 0
        setContent { MainFab(text = "Add", extended = false, onClick = { clicks++ }, hasNoAccounts = true) }
        onNodeWithTag("main-fab").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `extended shows text`() = runComposeUiTest {
        setContent { MainFab(text = "Add budget", extended = true, onClick = {}) }
        onNodeWithText("Add budget", useUnmergedTree = true).assertExists()
    }
}
