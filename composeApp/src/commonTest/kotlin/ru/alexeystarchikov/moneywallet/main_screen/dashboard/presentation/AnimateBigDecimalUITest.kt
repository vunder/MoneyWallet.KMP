package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.History
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AnimateBigDecimalUITest {

    @Test
    fun switchingLayoutBranchDoesNotReplayAnimation() = runComposeUiTest {
        val history = History(BigDecimal.fromInt(1), BigDecimal.fromInt(5))
        var portrait by mutableStateOf(true)
        var shown = BigDecimal.ZERO
        setContent {
            val targets = rememberAnimatedTargets()
            // Mirrors KpiHeader: rotation swaps Portrait/Landscape branches.
            if (portrait) {
                val v by animateBigDecimal(history, "daily", targets)
                shown = v
            } else {
                val v by animateBigDecimal(history, "daily", targets)
                shown = v
            }
        }
        waitForIdle()
        assertEquals(5.0, shown.doubleValue(false), 1e-3)

        mainClock.autoAdvance = false
        portrait = false
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(1000)
        assertEquals(5.0, shown.doubleValue(false), 1e-3)
    }

    @Test
    fun switchingPeriodShowsNewValueWithoutAnimation() = runComposeUiTest {
        val day = History(BigDecimal.fromInt(1), BigDecimal.fromInt(5))
        // Previous differs from current in the other period too, e.g. after a transaction.
        val month = History(BigDecimal.fromInt(20), BigDecimal.fromInt(30))
        var period by mutableStateOf("day")
        var shown = BigDecimal.ZERO
        setContent {
            val targets = rememberAnimatedTargets()
            val v by animateBigDecimal(if (period == "day") day else month, "income", targets, period)
            shown = v
        }
        waitForIdle()
        assertEquals(5.0, shown.doubleValue(false), 1e-3)

        mainClock.autoAdvance = false
        period = "month"
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertEquals(30.0, shown.doubleValue(false), 1e-3)
    }
}
