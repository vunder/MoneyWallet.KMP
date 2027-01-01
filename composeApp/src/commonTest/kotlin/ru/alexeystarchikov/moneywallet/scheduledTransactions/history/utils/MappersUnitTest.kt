package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.extensions.formatWith
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class MappersUnitTest {
    private val dateTimeFormatter = LocalDateTime.Formats.ISO //DateFormat.getDateTimeInstance()
    private val dateFormatter = LocalDate.Formats.ISO //DateFormat.getDateInstance()
    private lateinit var memoProcessorMock: MemoProcessor
    private lateinit var platformMock: Platform

    @BeforeTest
    fun setup() {
        memoProcessorMock = mock(MockMode.autofill)
        platformMock = mock {
            every { formatNumber(any(), any()) } returns ""
        }
    }

    @Test
    fun `toUiModel should not process memo when editMode is Edit`() = runTest {
//                clearMocks(memoProcessorMock)
        val details = ScheduleHistoryDetails(
            HistoryScheduledTransaction(
                editMode = ScheduleEditHistory.Edit,
                processingDate = LocalDate(2025, 1, 1).atTime(0, 0),
                nextPayDate = LocalDate(2025, 10, 10).atTime(1, 1)
            ),
            Account.UNKNOWN,
            null,
            null,
            null,
            emptyGuid(),
            Currency.UNKNOWN,
            false,
            emptyList(),
            null,
            null,
            emptyList()
        )

        details.toUiModel(::formatAmount, dateFormatter, dateTimeFormatter, memoProcessorMock)

        verifySuspend(VerifyMode.not) {
            memoProcessorMock.processTemplates(
                any(),
                any()
            )
        }
    }

    @Test
    fun `toUiModel should process memo with processingDate on Execute and EditAndExecute`() =
        runTest {
            listOf(
                ScheduleEditHistory.Execute,
                ScheduleEditHistory.EditAndExecute
            ).forEach { editMode ->
//                clearMocks(memoProcessorMock)
                val details = ScheduleHistoryDetails(
                    HistoryScheduledTransaction(
                        editMode = editMode,
                        processingDate = LocalDate(2025, 1, 1).atTime(0, 0),
                        nextPayDate = LocalDate(2025, 10, 10).atTime(1, 1)
                    ),
                    Account.UNKNOWN,
                    null,
                    null,
                    null,
                    emptyGuid(),
                    Currency.UNKNOWN,
                    false,
                    emptyList(),
                    null,
                    null,
                    emptyList()
                )

                details.toUiModel(
                    ::formatAmount,
                    dateFormatter,
                    dateTimeFormatter,
                    memoProcessorMock
                )

                verifySuspend(VerifyMode.exactly(1)) {
                    memoProcessorMock.processTemplates(
                        any<String>(),
                        details.schedule.processingDate!!
                    )
                }
                verifySuspend(VerifyMode.not) {
                    memoProcessorMock.processTemplates(
                        any<String>(),
                        details.schedule.nextPayDate
                    )
                }
            }
        }

    @Test
    fun `toUiModel should process memo with nextPayDate on everything except Edit and Execute and EditAndExecute`() =
        runTest {
            (ScheduleEditHistory.entries
                    - ScheduleEditHistory.Edit
                    - ScheduleEditHistory.Execute
                    - ScheduleEditHistory.EditAndExecute
                    ).forEach { editMode ->
//                clearMocks(memoProcessorMock)
                    val details = ScheduleHistoryDetails(
                        HistoryScheduledTransaction(
                            editMode = editMode,
                            processingDate = LocalDate(2025, 1, 1).atTime(0, 0),
                            nextPayDate = LocalDate(2025, 10, 10).atTime(1, 1)
                        ),
                        Account.UNKNOWN,
                        null,
                        null,
                        null,
                        emptyGuid(),
                        Currency.UNKNOWN,
                        false,
                        emptyList(),
                        null,
                        null,
                        emptyList()
                    )

                    details.toUiModel(
                        ::formatAmount,
                        dateFormatter,
                        dateTimeFormatter,
                        memoProcessorMock
                    )

                    verifySuspend(VerifyMode.exactly(1)) {
                        memoProcessorMock.processTemplates(
                            any<String>(),
                            details.schedule.nextPayDate
                        )
                    }
                    verifySuspend(VerifyMode.not) {
                        memoProcessorMock.processTemplates(
                            any<String>(),
                            details.schedule.processingDate!!
                        )
                    }
                }
        }

    @Test
    fun `toUiModel should format planned date and keep it empty for the first entry`() = runTest {
        val first = ScheduleHistoryDetails(
            schedule = HistoryScheduledTransaction(
                editMode = ScheduleEditHistory.Edit,
                processingDate = LocalDate(2025, 1, 1).atTime(0, 0)
            ),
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
            tags = emptyList()
        )
        val next = first.copy(plannedDate = LocalDate(2025, 10, 5).atTime(1, 1))

        val texts = listOf(first, next).map {
            it.toUiModel(::formatAmount, dateFormatter, dateTimeFormatter, memoProcessorMock).plannedDateText
        }

        assertEquals(listOf(null, "2025-10-05"), texts)
    }

    private fun formatAmount(amount: BigDecimal, currency: Currency) =
        amount.formatWith(
            platformMock,
            currency,
            true
        )
}
