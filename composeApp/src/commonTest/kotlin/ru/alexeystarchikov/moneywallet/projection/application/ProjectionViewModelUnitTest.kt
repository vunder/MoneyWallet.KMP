package ru.alexeystarchikov.moneywallet.projection.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.projection.domain.Period
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ProjectionViewModelUnitTest {
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var platformMock: Platform
    private lateinit var timeServiceMock: TimeService
    private lateinit var scheduleDaoMock: ScheduledTransactionDao

    private lateinit var sut: ProjectionViewModel

    @BeforeTest
    fun setup() {
        scheduleDaoMock = mock {
            every { getProjectionFlow() } returns flowOf(emptyList())
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { scheduledTransactionDao } returns scheduleDaoMock
        }
        preferenceAccessorMock = mock()
        memoProcessorMock = mock()
        platformMock = mock()
        timeServiceMock = mock()

        sut = ProjectionViewModel(
            databaseMock,
            preferenceAccessorMock,
            memoProcessorMock,
            platformMock,
            timeServiceMock
        )
    }

    @Test
    fun `period should be Months when setting factor more than 11`() = runTest {
        for (i in 0..11) {
            sut.setFactor(i.toFloat())
            val result = sut.period.first()
            assertIs<Period.Months>(result, "should be months for $i")
            assertEquals(i + 1, result.count)
        }
    }

    @Test
    fun `period should be Years when setting factor is more than 11`() = runTest {
        for (i in 12..20) {
            sut.setFactor(i.toFloat())
            val result = sut.period.first()
            assertIs<Period.Years>(result, "should be years for $i")
            assertEquals(i - 10, result.count)
        }
    }
}