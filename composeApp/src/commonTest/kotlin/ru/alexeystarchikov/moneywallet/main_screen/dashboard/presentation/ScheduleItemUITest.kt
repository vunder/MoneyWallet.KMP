package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onChild
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdue
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customLightColors
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ScheduleItemUITest {

    private fun makeSchedule(
        date: kotlinx.datetime.LocalDateTime,
        overdueType: ScheduleOverdue
    ) = ScheduleUiModel(
        id = emptyGuid(),
        amount = Amount.ExpenseAmount("$-80.99", BigDecimal.ZERO),
        date = TransactionDate(year = null, dateText = "20.11", timeText = "", value = date),
        accountName = "Test account",
        overdueType = overdueType,
        type = ScheduleType.EveryMonth
    )

    private fun runScheduleItemTest(
        overdueType: ScheduleOverdue,
        date: kotlinx.datetime.LocalDateTime,
        expectedColor: Color
    ) = runComposeUiTest {
        setContent {
            ScheduleItem(
                item = makeSchedule(date = date, overdueType = overdueType),
                onClick = {},
                onLongClick = {}
            )
        }

        // Column is the child of the test root; its merged config includes scheduleTitleBarColor
        val color = onRoot().onChild().fetchSemanticsNode().config[ScheduleTitleBarColorKey]
        assertEquals(expectedColor, color)
    }

    @Test
    fun titleBarIsRedWhenScheduleIsExpired() {
        val today = currentLocalDateTime().date
        runScheduleItemTest(
            overdueType = ScheduleOverdue.Overdue(3),
            date = today.plus(-3, DateTimeUnit.DAY).atTime(LocalTime(0, 0)),
            expectedColor = customLightColors.amountNegativeColor
        )
    }

    @Test
    fun titleBarIsOrangeWhenScheduleIsToday() {
        val today = currentLocalDateTime().date
        runScheduleItemTest(
            overdueType = ScheduleOverdue.Today,
            date = today.atTime(LocalTime(0, 0)),
            expectedColor = customLightColors.todayColor
        )
    }

    @Test
    fun titleBarIsGreenWhenScheduleIsTomorrow() {
        val today = currentLocalDateTime().date
        runScheduleItemTest(
            overdueType = ScheduleOverdue.Tomorrow,
            date = today.plus(1, DateTimeUnit.DAY).atTime(LocalTime(0, 0)),
            expectedColor = customLightColors.amountPositiveColor
        )
    }

    @Test
    fun titleBarIsRedWhenScheduleIsYesterday() {
        val today = currentLocalDateTime().date
        runScheduleItemTest(
            overdueType = ScheduleOverdue.Yesterday,
            date = today.plus(-1, DateTimeUnit.DAY).atTime(LocalTime(0, 0)),
            expectedColor = customLightColors.amountNegativeColor
        )
    }
}
