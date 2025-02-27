package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.utils

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import java.text.DateFormat
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
class MappersUnitTest {
    private val dateTimeFormatter = DateFormat.getDateTimeInstance()
    private val dateFormatter = DateFormat.getDateInstance()
    private lateinit var memoProcessorMock: MemoProcessor

    @BeforeEach
    fun setup() {
        memoProcessorMock = mockk {
            every { processTemplates(any<String>(), any<LocalDateTime>()) } returns ""
        }
    }

    @ParameterizedTest
    @EnumSource(value = ScheduleEditHistory::class, names = ["Execute", "EditAndExecute"])
    fun `toUiModel should process memo with processingDate on Execute and EditAndExecute`(editMode: ScheduleEditHistory) {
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

        details.toUiModel(dateFormatter, dateTimeFormatter, memoProcessorMock)

        verify(exactly = 1) {
            memoProcessorMock.processTemplates(
                any<String>(),
                details.schedule.processingDate!!
            )
        }
        verify(exactly = 0) {
            memoProcessorMock.processTemplates(
                any<String>(),
                details.schedule.nextPayDate
            )
        }
    }

    @ParameterizedTest
    @EnumSource(value = ScheduleEditHistory::class, names = ["Execute", "EditAndExecute"], mode = EnumSource.Mode.EXCLUDE)
    fun `toUiModel should process memo with nextPayDate on everything except Execute and EditAndExecute`(editMode: ScheduleEditHistory) {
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

        details.toUiModel(dateFormatter, dateTimeFormatter, memoProcessorMock)

        verify(exactly = 1) {
            memoProcessorMock.processTemplates(
                any<String>(),
                details.schedule.nextPayDate
            )
        }
        verify(exactly = 0) {
            memoProcessorMock.processTemplates(
                any<String>(),
                details.schedule.processingDate!!
            )
        }
    }
}