package ru.alexeystarchikov.moneywallet.main_screen.budgets.application

import androidx.lifecycle.SavedStateHandle
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.BudgetDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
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

        assertEquals(ids, savedStateHandleMock["categories"])
    }

    @Test
    fun `setSelectedReceivers should set value`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedReceivers(false, ids)

        assertEquals(ids, savedStateHandleMock["receivers"])
    }

    @Test
    fun `setSelectedProjects should set value`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedProjects(false, ids)

        assertEquals(ids, savedStateHandleMock["projects"])
    }

    @Test
    fun `setSelectedAccounts should set value`() = runTest {
        val ids = (1..3).map { Uuid.random() }

        sut.setSelectedAccounts(ids)

        assertEquals(ids, savedStateHandleMock["accounts"])
    }
}