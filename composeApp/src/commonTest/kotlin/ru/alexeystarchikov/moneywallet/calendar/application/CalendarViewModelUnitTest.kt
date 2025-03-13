package ru.alexeystarchikov.moneywallet.calendar.application

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.calendar.CalendarEvent
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.ScheduleOverdueCalculator
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import kotlin.test.BeforeTest
import kotlin.test.Test

class CalendarViewModelUnitTest {
    private lateinit var useCasesMock: CalendarUseCases
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var overdueCalculatorMock: ScheduleOverdueCalculator
    private lateinit var sut: CalendarViewModel

    @BeforeTest
    fun setup() {
        useCasesMock = mockk()
        preferenceAccessorMock = mockk {
            every { dateFormatFlow } returns flowOf("")
            every { timeFormat } returns ""
            every { showTimeFlow } returns flowOf(false)
            every { preserveDecimalsFlow } returns flowOf(false)
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields.all)
        }
        memoProcessorMock = mockk()
        overdueCalculatorMock = mockk()

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { accountDao } returns mockk {
                every { all } returns flowOf(emptyList())
            }
            every { scheduledTransactionDao } returns mockk {
                every { getScheduleOnDate(any<LocalDateTime>()) } returns flowOf(emptyList())
            }
            every { transactionDao } returns mockk {
                every { getTransactionsDetails(any<LocalDateTime>()) } returns flowOf(emptyList())
            }
        }

        sut = CalendarViewModel(
            useCasesMock,
            MoneyWalletDatabase(dbMock),
            preferenceAccessorMock,
            memoProcessorMock,
            overdueCalculatorMock
        )
    }

    @Test
    fun `onEvent with SelectDay`() = runTest {
        sut.onEvent(CalendarEvent.SelectDay(LocalDate(2025, 3, 13)))

        sut.listOfTransactionsCollections.first()
    }
}