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

    @Test
    fun switchingPeriodToSmallerExpenseShowsNewValueWithoutAnimation() =
        assertPeriodSwitchSnaps(
            from = "week" to History(BigDecimal.fromInt(-90), BigDecimal.fromInt(-100)),
            to = "day" to History(BigDecimal.fromInt(-5), BigDecimal.fromInt(-10)),
            key = "expense"
        )

    @Test
    fun switchingMonthToYearShowsNewValueWithoutAnimation() =
        assertPeriodSwitchSnaps(
            from = "month" to History(BigDecimal.fromInt(-200), BigDecimal.fromInt(-300)),
            to = "year" to History(BigDecimal.fromInt(-3000), BigDecimal.fromInt(-4000)),
            key = "expense"
        )

    @Test
    fun switchingYearToMonthShowsNewValueWithoutAnimation() =
        assertPeriodSwitchSnaps(
            from = "year" to History(BigDecimal.fromInt(-3000), BigDecimal.fromInt(-4000)),
            to = "month" to History(BigDecimal.fromInt(-200), BigDecimal.fromInt(-300)),
            key = "expense"
        )

    private fun assertPeriodSwitchSnaps(
        from: Pair<String, History>,
        to: Pair<String, History>,
        key: String
    ) = runComposeUiTest {
        var period by mutableStateOf(from.first)
        var shown = BigDecimal.ZERO
        setContent {
            val targets = rememberAnimatedTargets()
            val history = if (period == from.first) from.second else to.second
            val v by animateBigDecimal(history, key, targets, period)
            shown = v
        }
        waitForIdle()
        assertEquals(from.second.current.doubleValue(false), shown.doubleValue(false), 1e-3)

        mainClock.autoAdvance = false
        period = to.first
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        assertEquals(to.second.current.doubleValue(false), shown.doubleValue(false), 1e-3)
    }
}
