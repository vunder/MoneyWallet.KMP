package ru.alexeystarchikov.moneywallet.reports.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ReportQueryConditionBuilderImplUnitTest {
    private lateinit var configurationMock: ReportConfiguration
    private lateinit var sut: ReportQueryConditionBuilderImpl

    @BeforeTest
    fun setup() {
        configurationMock = mock()

        sut = ReportQueryConditionBuilderImpl(configurationMock)
    }

    @Test
    fun `hasCategories should be true when emptyCategory is false and categories is null`() {
        every { configurationMock.considerEmptyCategory() } returns false
        every { configurationMock.categories } returns null

        assertTrue(sut.hasCategories())
    }

    @Test
    fun `hasCategories should be true when emptyCategory is false and categories is empty`() {
        every { configurationMock.considerEmptyCategory() } returns false
        every { configurationMock.categories } returns emptyList()

        assertTrue(sut.hasCategories())
    }

    @Test
    fun `hasCategories should be true when emptyCategory is false and categories is not empty`() {
        every { configurationMock.considerEmptyCategory() } returns false
        every { configurationMock.categories } returns listOf(Uuid.random())

        assertTrue(sut.hasCategories())
    }

    @Test
    fun `hasCategories should be true when emptyCategory is true and categories is not empty`() {
        every { configurationMock.considerEmptyCategory() } returns false
        every { configurationMock.categories } returns listOf(Uuid.random())

        assertTrue(sut.hasCategories())
    }

    @Test
    fun `hasCategories should be false when emptyCategory is true and categories is null`() {
        every { configurationMock.considerEmptyCategory() } returns true
        every { configurationMock.categories } returns null

        assertFalse(sut.hasCategories())
    }

    @Test
    fun `hasCategories should be false when emptyCategory is true and categories is empty`() {
        every { configurationMock.considerEmptyCategory() } returns true
        every { configurationMock.categories } returns emptyList()

        assertFalse(sut.hasCategories())
    }

    @Test
    fun `hasProjects should be true when emptyCategory is false and projects is null`() {
        every { configurationMock.considerEmptyProject() } returns false
        every { configurationMock.projects } returns null

        assertTrue(sut.hasProjects())
    }

    @Test
    fun `hasProjects should be true when emptyCategory is false and projects is empty`() {
        every { configurationMock.considerEmptyProject() } returns false
        every { configurationMock.projects } returns emptyList()

        assertTrue(sut.hasProjects())
    }

    @Test
    fun `hasProjects should be true when emptyCategory is false and projects is not empty`() {
        every { configurationMock.considerEmptyProject() } returns false
        every { configurationMock.projects } returns listOf(Uuid.random())

        assertTrue(sut.hasProjects())
    }

    @Test
    fun `hasProjects should be true when emptyCategory is true and projects is not empty`() {
        every { configurationMock.considerEmptyProject() } returns false
        every { configurationMock.projects } returns listOf(Uuid.random())

        assertTrue(sut.hasProjects())
    }

    @Test
    fun `hasProjects should be false when emptyCategory is true and projects is null`() {
        every { configurationMock.considerEmptyProject() } returns true
        every { configurationMock.projects } returns null

        assertFalse(sut.hasProjects())
    }

    @Test
    fun `hasProjects should be false when emptyCategory is true and projects is empty`() {
        every { configurationMock.considerEmptyProject() } returns true
        every { configurationMock.projects } returns emptyList()

        assertFalse(sut.hasProjects())
    }

    @Test
    fun `append should add custom query text`() {
        val result = sut.append("foo").append(" and ").append("goo").build()

        assertEquals("foo and goo", result)
    }

    @Test
    fun `applyConfirmationFilter should not add anything when status is AnyTransaction`() {
        every { configurationMock.confirmation() } returns ConfirmStatus.AnyTransaction

        val result = sut.applyConfirmationFilter("boo").build()

        assertEquals("", result)
    }

    @Test
    fun `applyConfirmationFilter should add table name to result when status is ConfirmedTransactions`() {
        every { configurationMock.confirmation() } returns ConfirmStatus.ConfirmedTransactions

        val result = sut.applyConfirmationFilter("boo").build()

        assertTrue(
            result.contains("`boo`.IsConfirmed"),
            "'$result' does not contains quoted table table"
        )
    }

    @Test
    fun `applyConfirmationFilter should form query for confirmation when status is ConfirmedTransactions`() {
        every { configurationMock.confirmation() } returns ConfirmStatus.ConfirmedTransactions

        val result = sut.applyConfirmationFilter("boo").build()

        assertEquals(
            " AND (`boo`.IsConfirmed=1)",
            result
        )
    }

    @Test
    fun `applyConfirmationFilter should form query for confirmation when status is NotConfirmedTransactions`() {
        every { configurationMock.confirmation() } returns ConfirmStatus.NotConfirmedTransactions

        val result = sut.applyConfirmationFilter("boo").build()

        assertEquals(
            " AND (`boo`.IsConfirmed=0)",
            result
        )
    }

    @Test
    fun `applyConfirmationFilter should add table name to result when status is NotConfirmedTransactions`() {
        every { configurationMock.confirmation() } returns ConfirmStatus.NotConfirmedTransactions

        val result = sut.applyConfirmationFilter("boo").build()

        assertTrue(
            result.contains("`boo`.IsConfirmed"),
            "'$result' does not contains quoted table table"
        )
    }

    @Test
    fun `applyAccountsFilter should do nothing when accounts is null`() {
        every { configurationMock.accounts } returns null

        val result = sut.applyAccountsFilter("1").build()

        assertEquals("", result)
    }

    @Test
    fun `applyAccountsFilter should do nothing when accounts is empty`() {
        every { configurationMock.accounts } returns emptyList()

        val result = sut.applyAccountsFilter("1").build()

        assertEquals("", result)
    }

    @Test
    fun `applyAccountsFilter should form accounts query`() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        every { configurationMock.accounts } returns listOf(id1, id2)

        val result = sut.applyAccountsFilter("t").build()

        assertEquals(
            " AND (`t`.AccountAccountID IN (unhex('${id1.toHexString()}'),unhex('${id2.toHexString()}')))",
            result
        )
    }

    @Test
    fun `applyReceiversFilter should do nothing when considerEmptyReceiver is true and receivers is null`() {
        every { configurationMock.considerEmptyReceiver() } returns true
        every { configurationMock.receivers } returns null

        val result = sut.applyReceiversFilter().build()

        assertEquals("", result)
    }

    @Test
    fun `applyReceiversFilter should have null receiver when considerEmptyReceiver is true and receivers is empty`() {
        every { configurationMock.considerEmptyReceiver() } returns true
        every { configurationMock.receivers } returns emptyList()

        val result = sut.applyReceiversFilter("t1").build()

        assertEquals(" AND (`t1`.ReceiverReceiverID IS NULL)", result)
    }

    @Test
    fun `applyReceiversFilter should add not null condition when considerEmptyReceiver is false and receivers is null`() {
        every { configurationMock.considerEmptyReceiver() } returns false
        every { configurationMock.receivers } returns null

        val result = sut.applyReceiversFilter("t1").build()

        assertEquals(" AND (`t1`.ReceiverReceiverID IS NOT NULL)", result)
    }

    @Test
    fun `applyReceiversFilter should add not null condition when considerEmptyReceiver is false and receivers is empty`() {
        every { configurationMock.considerEmptyReceiver() } returns false
        every { configurationMock.receivers } returns emptyList()

        val result = sut.applyReceiversFilter("t2").build()

        assertEquals(" AND (`t2`.ReceiverReceiverID IS NOT NULL)", result)
    }

    @Test
    fun `applyReceiversFilter should use Transaction table by default`() {
        every { configurationMock.considerEmptyReceiver() } returns false
        every { configurationMock.receivers } returns emptyList()

        val result = sut.applyReceiversFilter().build()

        assertTrue(
            result.contains("`Transaction`.ReceiverReceiverID"),
            "`$result` should contains `Transaction`.ReceiverReceiverID"
        )
    }

    @Test
    fun `applyReceiversFilter should add list of accounts`() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        every { configurationMock.considerEmptyReceiver() } returns false
        every { configurationMock.receivers } returns listOf(id1, id2)

        val result = sut.applyReceiversFilter("t").build()

        assertEquals(
            " AND (`t`.ReceiverReceiverID IN (unhex('${id1.toHexString()}'),unhex('${id2.toHexString()}')))",
            result
        )
    }

    @Test
    fun `applyReceiversFilter should add list of accounts and null check`() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        every { configurationMock.considerEmptyReceiver() } returns true
        every { configurationMock.receivers } returns listOf(id1, id2)

        val result = sut.applyReceiversFilter("t").build()

        assertEquals(
            " AND (`t`.ReceiverReceiverID IN (unhex('${id1.toHexString()}'),unhex('${id2.toHexString()}')) OR `t`.ReceiverReceiverID IS NULL)",
            result
        )
    }

    @Test
    fun `applyProjectsFilter with projects and empty project`() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        every { configurationMock.considerEmptyProject() } returns true
        every { configurationMock.projects } returns listOf(id1, id2)

        val result = sut.applyProjectsFilter("123").build()

        assertEquals(
            " AND (`123`.ProjectProjectID IN (unhex('${id1.toHexString()}'),unhex('${id2.toHexString()}')) OR `123`.ProjectProjectID IS NULL)",
            result
        )
    }

    @Test
    fun `applyProjectsFilter with projects and without empty project`() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        every { configurationMock.considerEmptyProject() } returns false
        every { configurationMock.projects } returns listOf(id1, id2)

        val result = sut.applyProjectsFilter("123").build()

        assertEquals(
            " AND (`123`.ProjectProjectID IN (unhex('${id1.toHexString()}'),unhex('${id2.toHexString()}')))",
            result
        )
    }

    @Test
    fun `applyProjectsFilter without projects and with empty project`() {
        every { configurationMock.considerEmptyProject() } returns true
        every { configurationMock.projects } returns emptyList()

        val result = sut.applyProjectsFilter("123").build()

        assertEquals(
            " AND (`123`.ProjectProjectID IS NULL)",
            result
        )
    }

    @Test
    fun `applyProjectsFilter without projects and without empty project`() {
        every { configurationMock.considerEmptyProject() } returns false
        every { configurationMock.projects } returns emptyList()

        val result = sut.applyProjectsFilter("123").build()

        assertEquals(
            " AND (`123`.ProjectProjectID IS NOT NULL)",
            result
        )
    }

    @Test
    fun `applyTagsFilter with tags and no-tags`() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        every { configurationMock.withoutTags() } returns true
        every { configurationMock.tags } returns listOf(id1, id2)

        val result = sut.applyTagsFilter("123").build()

        assertEquals(
            " AND ((SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`123`.TransactionID) AND (TagTransaction.TagId IN (unhex('${id1.toHexString()}'),unhex('${id2.toHexString()}')))) > 0 OR (SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`123`.TransactionID)) = 0)",
            result
        )
    }

    @Test
    fun `applyTagsFilter with tags and no without tags`() {
        val id1 = Uuid.random()
        val id2 = Uuid.random()
        every { configurationMock.withoutTags() } returns false
        every { configurationMock.tags } returns listOf(id1, id2)

        val result = sut.applyTagsFilter("123").build()

        assertEquals(
            " AND ((SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`123`.TransactionID) AND (TagTransaction.TagId IN (unhex('${id1.toHexString()}'),unhex('${id2.toHexString()}')))) > 0)",
            result
        )
    }

    @Test
    fun `applyTagsFilter without tags and with no-tags`() {
        every { configurationMock.withoutTags() } returns true
        every { configurationMock.tags } returns emptyList()

        val result = sut.applyTagsFilter("123").build()

        assertEquals(
            " AND ((SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`123`.TransactionID)) = 0)",
            result
        )
    }

    @Test
    fun `applyTagsFilter without tags and without tags`() {
        every { configurationMock.withoutTags() } returns false
        every { configurationMock.tags } returns emptyList()

        val result = sut.applyTagsFilter("123").build()

        assertEquals(
            " AND ((SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`123`.TransactionID)) > 0)",
            result
        )
    }
}
