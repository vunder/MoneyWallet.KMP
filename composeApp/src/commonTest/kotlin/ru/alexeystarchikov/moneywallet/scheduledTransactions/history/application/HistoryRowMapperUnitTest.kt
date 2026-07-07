package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class HistoryRowMapperUnitTest {
    private val dateTimeFormat = LocalDateTime.Formats.ISO
    private val dateFormat = LocalDate.Formats.ISO

    @Test
    fun `map should keep previous null when previous id is missing`() = runTest {
        val daoMock = mock<HistoryScheduledTransactionDao>(MockMode.autofill)
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { historyScheduledTransactionDao } returns daoMock
        }
        val memoProcessorMock = mock<MemoProcessor>(MockMode.autofill)
        val mapper = HistoryRowMapper(databaseMock, memoProcessorMock)
        val current = details(historyId = Uuid.random(), previousId = null)

        val result = mapper.map(
            item = current,
            amountFormatter = { amount, _ -> amount.toString() },
            dateFormatter = dateFormat,
            dateTimeFormatter = dateTimeFormat
        )

        assertEquals(current.schedule.id.asString(), result.current.id)
        assertNull(result.previous)
        verifySuspend(VerifyMode.not) {
            daoMock.getHistoryItem(any())
        }
    }

    @Test
    fun `map should reuse cached previous item for same previous id`() = runTest {
        val previousId = Uuid.random()
        val daoMock = mock<HistoryScheduledTransactionDao>(MockMode.autofill)
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { historyScheduledTransactionDao } returns daoMock
        }
        val memoProcessorMock = mock<MemoProcessor>(MockMode.autofill)
        val mapper = HistoryRowMapper(databaseMock, memoProcessorMock)
        val previous = details(historyId = previousId)
        val firstCurrent = details(historyId = Uuid.random(), previousId = previousId)
        val secondCurrent = details(historyId = Uuid.random(), previousId = previousId)
        everySuspend { daoMock.getHistoryItem(previousId) } returns previous

        val first = mapper.map(
            item = firstCurrent,
            amountFormatter = { amount, _ -> amount.toString() },
            dateFormatter = dateFormat,
            dateTimeFormatter = dateTimeFormat
        )
        val second = mapper.map(
            item = secondCurrent,
            amountFormatter = { amount, _ -> amount.toString() },
            dateFormatter = dateFormat,
            dateTimeFormatter = dateTimeFormat
        )

        assertEquals(previous.schedule.id.asString(), first.previous?.id)
        assertEquals(previous.schedule.id.asString(), second.previous?.id)
        verifySuspend(VerifyMode.exactly(1)) {
            daoMock.getHistoryItem(previousId)
        }
    }

    private fun details(historyId: Uuid, previousId: Uuid? = null): ScheduleHistoryDetails {
        val tx = HistoryScheduledTransaction(
            id = historyId,
            editMode = ScheduleEditHistory.Edit,
            processingDate = LocalDate(2025, 1, 1).atTime(1, 1),
            nextPayDate = LocalDate(2025, 2, 1).atTime(1, 1),
            date = LocalDate(2025, 1, 1).atTime(1, 1),
            accountId = Uuid.random(),
            parentId = Uuid.random(),
            memo = "memo"
        )

        return ScheduleHistoryDetails(
            schedule = tx,
            account = Account.UNKNOWN,
            receiver = null,
            category = null,
            project = null,
            currencyId = emptyGuid(),
            currency = Currency.UNKNOWN,
            hasSplits = false,
            splits = emptyList(),
            otherTransaction = null,
            otherAccount = null,
            tags = emptyList(),
            previousHistoryId = previousId
        )
    }
}
