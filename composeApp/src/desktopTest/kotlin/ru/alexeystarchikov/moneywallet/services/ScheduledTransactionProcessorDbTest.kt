package ru.alexeystarchikov.moneywallet.services

import androidx.room3.Room
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.minus
import ru.alexeystarchikov.moneywallet.accounts.domain.CalculateInterestUseCase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ScheduledTransactionProcessorDbTest {
    private val database = MoneyWalletDatabase(
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    )

    @AfterTest
    fun close() = database.close()

    private val processor = ScheduledTransactionProcessor(
        database = database,
        memoProcessor = object : MemoProcessor {
            override suspend fun processTemplates(input: String?, date: LocalDateTime) = input
        },
        calculateInterestUseCase = mock<CalculateInterestUseCase> {
            everySuspend { invoke(any(), any(), any(), any()) } returns BigDecimal.fromInt(100)
        },
        widgetHelper = mock(MockMode.autoUnit),
        notifier = mock(MockMode.autofill),
        permissionsController = mock<PermissionsController>(MockMode.autofill) {
            every { canShowNotifications() } returns flowOf(false)
        },
        platform = mock(MockMode.autofill),
        transactionPreferences = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { preserveDecimalsFlow } returns flowOf(false)
        },
    )

    private suspend fun transactionCount(): Long {
        var count = 0L
        database.statement("SELECT count(*) FROM `Transaction`") { step(); count = getLong(0) }
        return count
    }

    @Test
    fun autoExecutionRunTwiceBooksOnlyOnce() = runTest {
        val today = currentLocalDateTime().date
        val due = LocalDateTime(today.year, today.month, today.day, 0, 0)
        database.scheduledTransactionDao.add(
            ScheduledTransaction(
                id = Uuid.random(),
                accountId = database.accountDao.all().first().id,
                amount = BigDecimal.fromInt(-100),
                date = due,
            ).apply { type = ScheduleType.EveryMonth; nextPayDate = due; isExecuteAutomatically = true }
        )

        processor.process(lastRun = null)
        processor.process(lastRun = null)

        assertEquals(1, transactionCount())
    }

    @Test
    fun interestAt235959BooksInterestAndTax() = runTest {
        val account = database.accountDao.all().first()
            .apply { additionalInfo = "${Account.INTEREST_RATE_INFO}=12&${Account.INCOME_TAX}=13" }
        database.accountDao.update(account)
        val yesterday = currentLocalDateTime().date.minus(1, DateTimeUnit.DAY)
        val due = LocalDateTime(yesterday.year, yesterday.month, yesterday.day, 23, 59, 59)
        database.scheduledTransactionDao.add(
            ScheduledTransaction(id = Uuid.random(), accountId = account.id, date = due)
                .apply { type = ScheduleType.AccountInterest; nextPayDate = due }
        )
        processor.process(lastRun = null)

        val booked = mutableListOf<Pair<String, String>>()
        database.statement("SELECT Amount, Date FROM `Transaction` ORDER BY Date") {
            while (step()) booked += getText(0) to getText(1)
        }
        assertEquals(2, booked.size, "expected interest + tax, got $booked")
        assertTrue(booked[1].second > booked[0].second, "tax not after interest: $booked")
    }
}
