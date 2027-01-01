package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduleChangeUnitTest {
    private val created = HistoryItemModel(
        id = "1",
        editMode = ScheduleEditHistory.Create,
        processingDateText = "07 Sep 2026 08:00:00",
        receiverName = "Netflix",
        accountName = "Cash",
        amount = Amount.ExpenseAmount("-100", BigDecimal.fromInt(-100)),
        categoryName = "Fun",
        projectName = null,
        memo = null,
        hasSplits = false,
        otherAccountName = null,
        type = ScheduleType.EveryMonth,
        repeatPeriod = null,
        repeatCount = null,
        nextPayDateText = "07 Sep 2026",
        payedCount = 0,
        tags = listOf("home", "tv")
    )
    private val edited = created.copy(
        id = "2",
        editMode = ScheduleEditHistory.Edit,
        plannedDateText = "07 Sep 2026"
    )

    @Test
    fun `no changes when nothing differs`() {
        assertEquals(emptyList(), edited.changesSince(created))
    }

    @Test
    fun `added value has no old value`() {
        assertEquals(
            listOf(ScheduleChange(ScheduleField.Memo, null, "Family plan")),
            edited.copy(memoTemplate = "Family plan").changesSince(created)
        )
    }

    @Test
    fun `changed value has both values`() {
        assertEquals(
            listOf(ScheduleChange(ScheduleField.Category, "Fun", "Subscriptions")),
            edited.copy(categoryName = "Subscriptions").changesSince(created)
        )
    }

    @Test
    fun `removed value has no new value`() {
        assertEquals(
            listOf(ScheduleChange(ScheduleField.Receiver, "Netflix", null)),
            edited.copy(receiverName = null).changesSince(created)
        )
    }

    @Test
    fun `empty text is the same as no value`() {
        assertEquals(emptyList(), edited.copy(memoTemplate = "").changesSince(created))
    }

    @Test
    fun `added tag is listed`() {
        assertEquals(
            listOf(ScheduleChange(ScheduleField.Tags, "home, tv", "home, tv, family")),
            edited.copy(tags = listOf("home", "tv", "family")).changesSince(created)
        )
    }

    @Test
    fun `removed tag is listed`() {
        assertEquals(
            listOf(ScheduleChange(ScheduleField.Tags, "home, tv", "home")),
            edited.copy(tags = listOf("home")).changesSince(created)
        )
    }

    @Test
    fun `removing all tags leaves no new value`() {
        assertEquals(
            listOf(ScheduleChange(ScheduleField.Tags, "home, tv", null)),
            edited.copy(tags = emptyList()).changesSince(created)
        )
    }

    @Test
    fun `tags in another order are not a change`() {
        assertEquals(emptyList(), edited.copy(tags = listOf("tv", "home")).changesSince(created))
    }

    @Test
    fun `memo edit after an execution does not list a date change`() {
        val afterExecution = edited.copy(
            memoTemplate = "Family plan",
            plannedDateText = "05 Oct 2026",
            nextPayDateText = "05 Oct 2026"
        )

        assertEquals(
            listOf(ScheduleChange(ScheduleField.Memo, null, "Family plan")),
            afterExecution.changesSince(created)
        )
    }

    @Test
    fun `edit of the next date lists it`() {
        assertEquals(
            listOf(ScheduleChange(ScheduleField.NextDate, "07 Sep 2026", "10 Sep 2026")),
            edited.copy(nextPayDateText = "10 Sep 2026").changesSince(created)
        )
    }

    @Test
    fun `edit and execute does not list the advanced date`() {
        val executed = edited.copy(
            editMode = ScheduleEditHistory.EditAndExecute,
            nextPayDateText = "07 Oct 2026"
        )

        assertEquals(emptyList(), executed.changesSince(created))
    }

    @Test
    fun `without a create or edit entry only the date can be compared`() {
        assertEquals(
            listOf(ScheduleChange(ScheduleField.NextDate, "07 Sep 2026", "10 Sep 2026")),
            edited.copy(nextPayDateText = "10 Sep 2026").changesSince(null)
        )
    }
}
