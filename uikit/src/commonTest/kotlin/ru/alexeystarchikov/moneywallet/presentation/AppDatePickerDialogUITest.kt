package ru.alexeystarchikov.moneywallet.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AppDatePickerDialogUITest {
    private var visible by mutableStateOf(true)
    private val selected = mutableListOf<LocalDate>()

    @Test
    fun clickOnDayAppliesDateAndClosesWhenSettingIsOn() = runComposeUiTest {
        showDialog(applyOnSelection = true)

        clickDay(17)

        assertEquals(listOf(LocalDate(2031, 1, 17)), selected)
        assertFalse(visible)
    }

    @Test
    fun clickOnAlreadySelectedDayAppliesItWhenSettingIsOn() = runComposeUiTest {
        showDialog(applyOnSelection = true)

        clickDay(15)

        assertEquals(listOf(LocalDate(2031, 1, 15)), selected)
        assertFalse(visible)
    }

    @Test
    fun clickOnDayWaitsForOkWhenSettingIsOff() = runComposeUiTest {
        showDialog(applyOnSelection = false)

        clickDay(17)
        assertTrue(visible)
        assertEquals(emptyList(), selected)

        onNodeWithText("OK").performClick()
        assertEquals(listOf(LocalDate(2031, 1, 17)), selected)
        assertFalse(visible)
    }

    @Test
    fun openingAndSwitchingMonthDoNotApplyDate() = runComposeUiTest {
        showDialog(applyOnSelection = true)

        onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        waitForIdle()

        assertTrue(visible)
        assertEquals(emptyList(), selected)
    }

    @Test
    fun typedDateWaitsForOkWhenSettingIsOn() = runComposeUiTest {
        showDialog(applyOnSelection = true)

        // The first button switches to text input
        onAllNodes(hasClickAction())[0].performClick()
        // Same digits for day and month: valid in both orders
        onNode(hasSetTextAction()).performTextReplacement("02022031")
        waitForIdle()
        assertTrue(visible)
        assertEquals(emptyList(), selected)

        onNodeWithText("OK").performClick()
        assertEquals(listOf(LocalDate(2031, 2, 2)), selected)
        assertFalse(visible)
    }

    private fun ComposeUiTest.showDialog(applyOnSelection: Boolean) = setContent {
        AppTheme {
            CompositionLocalProvider(LocalApplyDateOnSelection provides applyOnSelection) {
                if (visible)
                    AppDatePickerDialog(
                        initialDate = LocalDate(2031, 1, 15),
                        onDateSelected = { selected += it },
                        onDismiss = { visible = false }
                    )
            }
        }
    }

    /** Day texts are localized full dates, so only the day number is matched. */
    private fun ComposeUiTest.clickDay(day: Int) =
        onNode(hasText(day.toString(), substring = true) and hasClickAction()).performClick()
}
