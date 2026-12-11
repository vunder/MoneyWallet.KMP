package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.schedule_skip_ends_series_warning
import org.jetbrains.compose.resources.getString

@OptIn(ExperimentalTestApi::class)
class ScheduleSkipDialogUITest {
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
        val warning = getString(Res.string.schedule_skip_ends_series_warning)
        if (endsSeries) onNodeWithText(warning).assertIsDisplayed()
        else onNodeWithText(warning).assertDoesNotExist()
    }

    @Test
    fun showsWarningWhenSkipEndsSeries() = show(endsSeries = true)

    @Test
    fun hidesWarningWhenSeriesContinues() = show(endsSeries = false)
}
