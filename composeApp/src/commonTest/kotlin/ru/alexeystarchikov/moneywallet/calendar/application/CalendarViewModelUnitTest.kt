package ru.alexeystarchikov.moneywallet.calendar.application

import androidx.room3.RoomRawQuery
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.calendar.CalendarEvent
import ru.alexeystarchikov.moneywallet.calendar.useCases.CalendarUseCases
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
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
    private lateinit var platformMock: Platform
    private lateinit var sut: CalendarViewModel

    @BeforeTest
    fun setup() {
        useCasesMock = mock()
        preferenceAccessorMock = mock {
            every { dateFormatFlow } returns flowOf("")
            every { timeFormat } returns ""
            every { showTimeFlow } returns flowOf(false)
            every { preserveDecimalsFlow } returns flowOf(false)
            every { transactionTemplateFieldsFlow } returns flowOf(TransactionTemplateFields.all)
        }
        memoProcessorMock = mock()
        overdueCalculatorMock = mock()

        val accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(emptyList())
        }
        val accountRepoMock = AccountRepository(accountDaoMock)
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountRepo } returns accountRepoMock
            every { scheduledTransactionDao } returns mock {
                every { getScheduleOnDate(any<LocalDateTime>()) } returns flowOf(emptyList())
            }
            every { transactionDao } returns mock {
                every { getTransactionsDetailsList(any<RoomRawQuery>()) } returns flowOf(emptyList())
            }
        }
        platformMock = mock()

        sut = CalendarViewModel(
            useCasesMock,
            databaseMock,
            preferenceAccessorMock,
            memoProcessorMock,
            overdueCalculatorMock,
            platformMock
        )
    }

    @Test
    fun `onEvent with SelectDay`() = runTest {
        sut.onEvent(CalendarEvent.SelectDay(LocalDate(2025, 3, 13)))

        sut.listOfTransactionsCollections.first()
    }
}
