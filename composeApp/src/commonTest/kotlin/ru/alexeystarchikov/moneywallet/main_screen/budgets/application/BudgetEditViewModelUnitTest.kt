package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.lifecycle.SavedStateHandle
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.convertToString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.BudgetType
import java.math.BigDecimal
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.uuid.Uuid

class BudgetEditViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var budgetDaoMock: BudgetDao
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var sut: BudgetEditViewModel

    @BeforeTest
    fun setup() {
        savedStateHandleMock = SavedStateHandle()

        budgetDaoMock = mockk(relaxed = true)
        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
            every { budgetDao } returns budgetDaoMock
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        transactionPrefsAccessorMock = mockk(relaxed = true)

        sut = BudgetEditViewModel(savedStateHandleMock, databaseMock, transactionPrefsAccessorMock)
    }

    @Test
    fun `setSelectedCategories should set value`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedCategories(ids)

        assertEquals(ids.map { it.asString() }, savedStateHandleMock["categories"])
    }

    @Test
    fun `setSelectedReceivers should set value`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedReceivers(false, ids)

        assertEquals(ids.map { it.asString() }, savedStateHandleMock["receivers"])
    }

    @Test
    fun `setSelectedProjects should set value`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedProjects(false, ids)

        assertEquals(ids.map { it.asString() }, savedStateHandleMock["projects"])
    }

    @Test
    fun `setSelectedAccounts should set value`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedAccounts(ids)

        assertEquals(ids.map { it.asString() }, savedStateHandleMock["accounts"])
    }

    @Test
    fun `setType should set type`() = runTest {
        BudgetType.entries.forEach { type ->
            sut.setType(type)

            assertEquals(type, sut.type.first())
        }
    }

    @Test
    fun `setType should set weekly date range`() = runTest {
        sut.setType(BudgetType.Weekly)

        assertEquals(1, savedStateHandleMock["date-start"])
        assertEquals(7, savedStateHandleMock["date-end"])
    }

    @Test
    fun `setType should set custom weekly date range`() = runTest {
        listOf((5 to 2), (1 to 4), (6 to 7)).forEach { (start, end) ->
            sut.setDateRange(start, end)
            sut.setType(BudgetType.Weekly)

            assertEquals(start, savedStateHandleMock["date-start"])
            assertEquals(end, savedStateHandleMock["date-end"])
        }
    }

    @Test
    fun `setType should set monthly date range`() = runTest {
        sut.setType(BudgetType.Monthly)

        assertEquals(1, savedStateHandleMock["date-start"])
        assertEquals(31, savedStateHandleMock["date-end"])
    }

    @Test
    fun `setType should set custom monthly date range`() = runTest {
        listOf((1 to 30), (5 to 1), (20 to 28)).forEach { (start, end) ->
            sut.setDateRange(start, end)
            sut.setType(BudgetType.Monthly)

            assertEquals(start, savedStateHandleMock["date-start"])
            assertEquals(end, savedStateHandleMock["date-end"])
        }
    }

    @Test
    fun `setType should set yearly date range`() = runTest {
        sut.setType(BudgetType.Yearly)

        assertEquals(1, savedStateHandleMock["date-start"])
        assertEquals(12, savedStateHandleMock["date-end"])
    }

    @Test
    fun `setType should set custom yearly date range`() = runTest {
        listOf((1 to 10), (9 to 4), (6 to 9)).forEach { (start, end) ->
            sut.setDateRange(start, end)
            sut.setType(BudgetType.Yearly)

            assertEquals(start, savedStateHandleMock["date-start"])
            assertEquals(end, savedStateHandleMock["date-end"])
        }
    }

    @Test
    fun `setLimit should set limit value`() {
        sut.setLimit(BigDecimal(12.6))

        assertEquals(BigDecimal(12.6).convertToString(), savedStateHandleMock["limit"])
    }

    @Test
    fun `setSelectedCategories should set categories`() {
        val ids = listOf(Uuid.new(), Uuid.NIL, Uuid.random())
        sut.setSelectedCategories(ids)

        assertEquals(ids.map { it.asString() }, savedStateHandleMock["categories"])
    }

    @Test
    fun `setSelectedProjects should set projects`() {
        val ids = listOf(Uuid.new(), Uuid.NIL, Uuid.random())
        sut.setSelectedProjects(true, ids)

        assertEquals(ids.map { it.asString() }, savedStateHandleMock["projects"])
        assertTrue(savedStateHandleMock["null_project"]!!)
    }

    @Test
    fun `setSelectedAccounts should set accounts`() {
        val ids = listOf(Uuid.new(), Uuid.NIL, Uuid.random())
        sut.setSelectedAccounts(ids)

        assertEquals(ids.map { it.asString() }, savedStateHandleMock["accounts"])
    }
}