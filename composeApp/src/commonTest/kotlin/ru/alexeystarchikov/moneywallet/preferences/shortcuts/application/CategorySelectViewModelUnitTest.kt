package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import dev.mokkery.verify.VerifyMode
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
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
        applicationPrefsAccessorMock = mock(MockMode.autofill)
        transactionPrefsAccessorMock = mock(MockMode.autofill)

        val databaseMock = mock<IMoneyWalletDatabase>(MockMode.autofill) {
            every { categoryDao } returns mock {
                every { getStructured() } returns structuredFlow
            }
        }

        sut = CategorySelectViewModel(
            databaseMock,
            applicationPrefsAccessorMock,
            transactionPrefsAccessorMock
        )
    }

    @Test
    fun `setLastUsedCategoryId should set category in preferences`() = runTest {
        val id = Uuid.random()

        sut.setLastUsedCategoryId(id).join()

        verifySuspend { applicationPrefsAccessorMock.setLastUsedCategoryId(id) }
        verifySuspend(VerifyMode.exactly(0)) { applicationPrefsAccessorMock.setLastUsedAccountId(id) }
    }

    @Test
    fun `setLastUsedTransferAccountId should set category in preferences`() = runTest {
        val id = Uuid.random()

        sut.setLastUsedTransferAccountId(id).join()

        verifySuspend { applicationPrefsAccessorMock.setLastUsedTransferAccountId(id) }
        verifySuspend(VerifyMode.exactly(0)) { applicationPrefsAccessorMock.setLastUsedCategoryId(id) }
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