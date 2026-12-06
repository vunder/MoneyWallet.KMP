package ru.alexeystarchikov.moneywallet.domain

import dev.mokkery.MockMode
import dev.mokkery.mock
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Currency

class ScheduleUiModelUnitTest {
    private suspend fun map(repeatCount: Int?, payedCount: Int) = ScheduleUiModel.from(
        details = ScheduleDetails(
            transaction = ScheduledTransaction(type = ScheduleType.EveryMonth, repeatCount = repeatCount, payedCount = payedCount),
            currencyID = Uuid.new(),
            currency = Currency.UNKNOWN
        ),
        amountText = "",
        currencyMultiplier = 1.0,
        yearProvider = { null },
        dateProvider = { "" },
        overdueProvider = { ScheduleOverdue.Today },
        memoProcessor = mock<MemoProcessor>(MockMode.autofill),
        hasMemo = false
    )

    @Test
    fun mapsRemainingOccurrencesOfLimitedSeries() = runTest {
        assertEquals(2, map(repeatCount = 5, payedCount = 3).remainingOccurrences)
    }

    @Test
    fun endlessSeriesHasNoRemainingOccurrences() = runTest {
        assertNull(map(repeatCount = null, payedCount = 3).remainingOccurrences)
    }
}
