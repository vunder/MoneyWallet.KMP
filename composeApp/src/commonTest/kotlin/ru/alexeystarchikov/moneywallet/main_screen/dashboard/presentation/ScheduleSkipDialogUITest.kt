package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ScheduleSkipDialogUITest {
    private val warning = "Skipping will finish this series — no payments will remain."

    private fun show(endsSeries: Boolean) = runComposeUiTest {
        setContent {
            ScheduleSkipDialog(
                date = "01.02",
                amount = "$1",
                skipCount = mutableStateOf(1),
                onIncSkip = {},
                onDecSkip = {},
                nextDate = mutableStateOf(""),
                endsSeries = endsSeries,
                onConfirm = {},
                onDismiss = {}
            )
        }
        if (endsSeries) onNodeWithText(warning).assertIsDisplayed()
        else onNodeWithText(warning).assertDoesNotExist()
    }

    @Test
    fun showsWarningWhenSkipEndsSeries() = show(endsSeries = true)

    @Test
    fun hidesWarningWhenSeriesContinues() = show(endsSeries = false)
}
