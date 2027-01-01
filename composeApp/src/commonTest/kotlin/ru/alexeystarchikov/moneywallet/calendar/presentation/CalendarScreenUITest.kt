package ru.alexeystarchikov.moneywallet.calendar.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.room3.RoomRawQuery
import com.kizitonwose.calendar.core.now
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.YearMonth
import ru.alexeystarchikov.moneywallet.calendar.application.CalendarViewModel
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import ru.alexeystarchikov.moneywallet.calendar.useCases.GetMonthlyEventUseCase
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CalendarScreenUITest {
    private val owner = object : LifecycleOwner {
        override val lifecycle = LifecycleRegistry.createUnsafe(this)
    }

    @Test
    fun `each date is under its weekday when the week starts on Monday`() = runComposeUiTest {
        setCalendar(firstDayOfWeek = 1)

        assertDatesAreUnderTheirWeekdays(firstWeekday = 0)
    }

    @Test
    fun `each date is under its weekday when the week starts on Sunday`() = runComposeUiTest {
        setCalendar(firstDayOfWeek = 7)

        assertDatesAreUnderTheirWeekdays(firstWeekday = 6)
    }

    /** [firstWeekday] is an index in the Monday-first names. */
    private fun ComposeUiTest.assertDatesAreUnderTheirWeekdays(firstWeekday: Int) {
        val names = currentPlatform.getShortWeekNames()
        assertEquals(names[firstWeekday], names.minBy { centerOf(it) }, "First weekday label")

        val month = YearMonth.now()
        // A full week of dates that the neighbour months never repeat in the grid
        for (day in 14..20) {
            val weekday = names[LocalDate(month.year, month.month, day).dayOfWeek.ordinal]
            assertEquals(centerOf(weekday), centerOf(day.toString()), 2f, "$day is $weekday")
        }
    }

    private fun ComposeUiTest.centerOf(text: String): Float =
        onNodeWithText(text).fetchSemanticsNode().boundsInRoot.center.x

    private fun ComposeUiTest.setCalendar(firstDayOfWeek: Int) {
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        val accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(emptyList())
        }
        val viewModel = CalendarViewModel(
            useCases = mock<CalendarUseCases> {
                every { getMonthlyEventUseCase } returns mock<GetMonthlyEventUseCase> {
                    every { invoke(any()) } returns flowOf(emptyMap())
                }
            },
            database = mock<IMoneyWalletDatabase> {
                every { accountRepo } returns AccountRepository(accountDaoMock)
                every { scheduledTransactionDao } returns mock {
                    every { getScheduleOnDate(any<LocalDateTime>()) } returns flowOf(emptyList())
                }
                every { transactionDao } returns mock {
                    every { getTransactionsDetailsList(any<RoomRawQuery>()) } returns flowOf(emptyList())
                }
            },
            preferenceAccessor = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
                every { dateFormatFlow } returns flowOf("dd.MM")
                every { timeFormat } returns "HH:mm"
                every { showTimeFlow } returns flowOf(false)
                every { preserveDecimalsFlow } returns flowOf(false)
                every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields.all)
            },
            memoProcessor = mock(MockMode.autofill),
            overdueCalculator = mock(MockMode.autofill),
            platform = mock(MockMode.autofill)
        )
        setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                CalendarScreen(
                    viewModel = viewModel,
                    onAddTransaction = {},
                    onEditTransaction = {},
                    onEditScheduledTransaction = {},
                    onGoBack = {},
                    firstDayOfWeek = firstDayOfWeek
                )
            }
        }
        waitForIdle()
    }
}
