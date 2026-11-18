package ru.alexeystarchikov.moneywallet.helpers

import dev.mokkery.MockMode
import dev.mokkery.answering.calls
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.TransactionDao
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ScheduledTransactionExecuteUnitTest {

    @Test
    fun allWritesOfOneExecutionRunInsideOneDatabaseTransaction() = runTest {
        var inTransaction = false
        val writes = mutableListOf<Pair<String, Boolean>>()
        fun record(name: String) = writes.add(name to inTransaction)

        val transactionDao = mock<TransactionDao>(MockMode.autofill) {
            everySuspend { add(any<Transaction>()) } calls { record("transaction.add") }
        }
        val scheduledDao = mock<ScheduledTransactionDao>(MockMode.autofill) {
            everySuspend { getSplits(any()) } returns emptyList()
            everySuspend { updateSchedule(any(), any(), any()) } calls { record("schedule.update") }
            everySuspend { remove(any<ScheduledTransaction>()) } calls { record("schedule.remove") }
        }
        val historyDao = mock<HistoryScheduledTransactionDao>(MockMode.autofill) {
            every { getLastHistory(any()) } returns flowOf(null)
        }
        val tagDao = mock<TagDao>(MockMode.autofill) {
            everySuspend { getScheduledTags(any()) } returns emptyList()
        }
        val database = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { this@mock.transactionDao } returns transactionDao
            every { scheduledTransactionDao } returns scheduledDao
            every { historyScheduledTransactionDao } returns historyDao
            every { this@mock.tagDao } returns tagDao
            every { accountDao } returns mock<AccountDao>(MockMode.autofill)
            everySuspend { runInTransaction(any()) } calls { (body: suspend () -> Unit) ->
                inTransaction = true
                try { body() } finally { inTransaction = false }
            }
        }
        val memoProcessor = mock<MemoProcessor>(MockMode.autofill) {
            everySuspend { processTemplates(any(), any()) } calls { (input: String?, _: Any) -> input }
        }

        ScheduledTransaction(id = Uuid.random()).execute(database, memoProcessor)

        assertTrue(writes.any { it.first == "transaction.add" }, "transaction was not added")
        assertTrue(writes.any { it.first.startsWith("schedule.") }, "schedule was not advanced")
        assertTrue(writes.all { it.second }, "writes outside a DB transaction: ${writes.filterNot { it.second }}")
    }
}
