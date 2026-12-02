package ru.alexeystarchikov.moneywallet.main_screen.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SchedulePostponeDialogUITest {

    @Test
    fun customDateDefaultsToNextPayDate() = runComposeUiTest {
        val nextPayDate = LocalDateTime(2030, 5, 15, 12, 0)
        var confirmed: LocalDateTime? = null
        setContent {
            SchedulePostponeDialog(date = nextPayDate, onDismiss = {}, onConfirm = { confirmed = it })
        }

        onNodeWithText("Select date").performClick()
        onNodeWithText("OK").performClick()

        assertEquals(nextPayDate, confirmed)
    }
}
