package ru.alexeystarchikov.moneywallet.helpers

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.matcher.matches
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScheduledTransactionHelperUnitTest {
    @Test
    fun isNothingToExecute_false() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.type = ScheduleType.EveryDay
        assertFalse(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.repeatCount = 10
        assertFalse(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.payedCount = 6
        assertFalse(scheduledTransaction.isNothingToExecute())
    }

    @Test
    fun isNothingToExecute_true() {
        val scheduledTransaction = ScheduledTransaction()
        scheduledTransaction.type = ScheduleType.Once
        assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.type = ScheduleType.EveryDay
        scheduledTransaction.repeatCount = 7
        scheduledTransaction.payedCount = 7
        assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.payedCount = 10
        assertTrue(scheduledTransaction.isNothingToExecute())
        scheduledTransaction.type = ScheduleType.Once
        assertTrue(scheduledTransaction.isNothingToExecute())
    }

    @Test
    fun `updateHistory should add history item with source Memo when no executed transaction`() =
        runTest {
            val daoMock = mock<HistoryScheduledTransactionDao> {
                everySuspend { add(any<HistoryScheduledTransaction>()) } returns Unit
                everySuspend { getLastProcessingDate(any()) } returns null
            }
            val dbMock = mock<IMoneyWalletDatabase> {
                every { historyScheduledTransactionDao } returns daoMock
            }
            val schedule = ScheduledTransaction(
                memo = "My test memo"
            )

            schedule.updateHistory(
                database = dbMock,
                otherModel = null,
                scheduledSplits = emptyList(),
                scheduledTags = emptyList(),
                editMode = ScheduleEditHistory.Edit,
                increaseTime = false,
                executed = null,
                otherExecuted = null
            )

            verifySuspend(VerifyMode.exactly(1)) {
                daoMock.add(matches { x: HistoryScheduledTransaction -> x.memo == "My test memo" })
            }
        }

    @Test
    fun `updateHistory should add other history item with source Memo when no executed transaction`() =
        runTest {
            val daoMock = mock<HistoryScheduledTransactionDao> {
                everySuspend { add(any<HistoryScheduledTransaction>()) } returns Unit
                everySuspend { getLastProcessingDate(any()) } returns null
                everySuspend { update(any()) } returns Unit
            }
            val dbMock = mock<IMoneyWalletDatabase> {
                every { historyScheduledTransactionDao } returns daoMock
            }
            val schedule = ScheduledTransaction(
                memo = "My test memo"
            )

            schedule.updateHistory(
                database = dbMock,
                otherModel = schedule.copy(memo = "My other test memo"),
                scheduledSplits = emptyList(),
                scheduledTags = emptyList(),
                editMode = ScheduleEditHistory.Edit,
                increaseTime = false,
                executed = null,
                otherExecuted = null
            )

            verifySuspend {
                daoMock.add(matches { x: HistoryScheduledTransaction -> x.memo == "My other test memo" })
            }
        }

    @Test
    fun `updateHistory should add history item with executed transaction Memo when has executed transaction`() =
        runTest {
            val daoMock = mock<HistoryScheduledTransactionDao> {
                everySuspend { add(any<HistoryScheduledTransaction>()) } returns Unit
                everySuspend { getLastProcessingDate(any()) } returns null
            }
            val dbMock = mock<IMoneyWalletDatabase> {
                every { historyScheduledTransactionDao } returns daoMock
            }
            val schedule = ScheduledTransaction(
                memo = "My test memo"
            )

            schedule.updateHistory(
                database = dbMock,
                otherModel = null,
                scheduledSplits = emptyList(),
                scheduledTags = emptyList(),
                editMode = ScheduleEditHistory.Edit,
                increaseTime = false,
                executed = Transaction(memo = "Some memo"),
                otherExecuted = null
            )

            verifySuspend(VerifyMode.exactly(1)) {
                daoMock.add(matches { x: HistoryScheduledTransaction -> x.memo == "Some memo" })
            }
        }

    @Test
    fun `updateHistory should add other history item with executed transaction Memo when has executed transaction`() =
        runTest {
            val daoMock = mock<HistoryScheduledTransactionDao> {
                everySuspend { add(any<HistoryScheduledTransaction>()) } returns Unit
                everySuspend { getLastProcessingDate(any()) } returns null
                everySuspend { update(any<HistoryScheduledTransaction>()) } returns Unit
            }
            val dbMock = mock<IMoneyWalletDatabase> {
                every { historyScheduledTransactionDao } returns daoMock
            }
            val schedule = ScheduledTransaction(
                memo = "My test memo"
            )

            schedule.updateHistory(
                database = dbMock,
                otherModel = schedule.copy(memo = "My other test memo"),
                scheduledSplits = emptyList(),
                scheduledTags = emptyList(),
                editMode = ScheduleEditHistory.Edit,
                increaseTime = false,
                executed = Transaction(memo = "Some memo"),
                otherExecuted = Transaction(memo = "Some other memo")
            )

            verifySuspend {
                daoMock.add(matches { x: HistoryScheduledTransaction -> x.memo == "Some other memo" })
            }
        }
}
