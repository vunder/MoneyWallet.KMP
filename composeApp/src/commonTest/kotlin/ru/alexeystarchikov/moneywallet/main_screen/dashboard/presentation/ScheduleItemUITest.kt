package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.ui.test.ExperimentalTestApi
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
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ScheduleItemUITest {

    @Test
    fun rendersWithoutCrashWhenScheduleIsExpired() = runComposeUiTest {
        val today = currentLocalDateTime().date
        val expiredDate = today.plus(-3, DateTimeUnit.DAY).atTime(LocalTime(0, 0))

        setContent {
            ScheduleItem(
                item = ScheduleUiModel(
                    id = emptyGuid(),
                    amount = Amount.ExpenseAmount("$-80.99", BigDecimal.ZERO),
                    date = TransactionDate(
                        year = null,
                        dateText = "20.11",
                        timeText = "",
                        value = expiredDate
                    ),
                    accountName = "Test account",
                    overdueType = ScheduleOverdue.Overdue,
                    type = ScheduleType.EveryMonth
                ),
                onClick = {},
                onLongClick = {}
            )
        }
    }

    @Test
    fun rendersWithoutCrashWhenScheduleIsToday() = runComposeUiTest {
        val today = currentLocalDateTime().date.atTime(LocalTime(0, 0))

        setContent {
            ScheduleItem(
                item = ScheduleUiModel(
                    id = emptyGuid(),
                    amount = Amount.IncomeAmount("$900.00", BigDecimal.ZERO),
                    date = TransactionDate(
                        year = null,
                        dateText = "20.11",
                        timeText = "",
                        value = today
                    ),
                    accountName = "Bank Account",
                    overdueType = ScheduleOverdue.Today,
                    type = ScheduleType.Once
                ),
                onClick = {},
                onLongClick = {}
            )
        }
    }

    @Test
    fun rendersWithoutCrashWhenScheduleIsTomorrow() = runComposeUiTest {
        val today = currentLocalDateTime().date
        val tomorrow = today.plus(1, DateTimeUnit.DAY).atTime(LocalTime(0, 0))

        setContent {
            ScheduleItem(
                item = ScheduleUiModel(
                    id = emptyGuid(),
                    amount = Amount.IncomeAmount("$500.00", BigDecimal.ZERO),
                    date = TransactionDate(
                        year = null,
                        dateText = "21.11",
                        timeText = "",
                        value = tomorrow
                    ),
                    accountName = "Bank Account",
                    overdueType = ScheduleOverdue.Tomorrow,
                    type = ScheduleType.EveryWeek
                ),
                onClick = {},
                onLongClick = {}
            )
        }
    }
}
