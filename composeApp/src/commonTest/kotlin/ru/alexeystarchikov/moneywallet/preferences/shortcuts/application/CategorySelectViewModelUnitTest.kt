package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class CategorySelectViewModelUnitTest {
    private val structuredFlow = MutableSharedFlow<List<CategoryWithLevel>>(1)
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var sut: CategorySelectViewModel

    @BeforeTest
    fun setup() {
        applicationPrefsAccessorMock = mockk(relaxed = true)
        transactionPrefsAccessorMock = mockk(relaxed = true)

        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
            every { categoryDao } returns mockk {
                every { getStructured() } returns structuredFlow
            }
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        sut = CategorySelectViewModel(
            databaseMock,
            applicationPrefsAccessorMock,
            transactionPrefsAccessorMock
        )
    }

    @Test
    fun `setLastUsedCategoryId should set category in preferences`() = runTest {
        val id = Uuid.random()

        sut.setLastUsedCategoryId(id)

        coVerify { applicationPrefsAccessorMock.setLastUsedCategoryId(id) }
        coVerify(exactly = 0) { applicationPrefsAccessorMock.setLastUsedAccountId(id) }
    }

    @Test
    fun `setLastUsedTransferAccountId should set category in preferences`() = runTest {
        val id = Uuid.random()

        sut.setLastUsedTransferAccountId(id)

        coVerify { applicationPrefsAccessorMock.setLastUsedTransferAccountId(id) }
        coVerify(exactly = 0) { applicationPrefsAccessorMock.setLastUsedCategoryId(id) }
    }

    @Test
    fun `categories should form categories with paddings according to level`() = runTest {
        structuredFlow.emit(
            listOf(
                CategoryWithLevel(name = "C1", level = 0),
                CategoryWithLevel(name = "C2", level = 1),
                CategoryWithLevel(name = "C3", level = 2)
            )
        )

        val result = sut.categories.first()

        assertEquals("C1", result[0].name)
        assertEquals("     C2", result[1].name)
        assertEquals("          C3", result[2].name)
    }
}