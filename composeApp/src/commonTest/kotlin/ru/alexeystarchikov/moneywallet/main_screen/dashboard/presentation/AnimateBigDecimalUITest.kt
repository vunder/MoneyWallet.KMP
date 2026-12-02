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
            // Mirrors CardsContent: rotation swaps Portrait/Landscape branches.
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
}
