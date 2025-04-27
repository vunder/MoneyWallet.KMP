package ru.alexeystarchikov.moneywallet.transactions.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.models.TransactionFilterModeEnum
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TransactionsListViewModelUnitTest {
    private lateinit var savedStateHandleMock: SavedStateHandle
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var useCasesFactoryMock: TransactionsUseCasesFactory
    private lateinit var widgetHelperMock: WidgetHelper
    private lateinit var platformMock: Platform
    private lateinit var sut: TransactionsListViewModel

    @BeforeTest
    fun setup() {
        savedStateHandleMock = SavedStateHandle()

        applicationPrefsAccessorMock = mock {
            every { yearlyDashboardValuesMonthFlow } returns flowOf(1)
            every { transactionOperationsFlow } returns flowOf(TransactionOperations.None)
        }

        transactionPrefsAccessorMock = mock()

        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(emptyList())
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { currencyDao } returns currencyDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
        }

        useCasesFactoryMock = mock {
            every { getDeleteTransactionsUseCase() } returns DeleteTransactionsUseCase(databaseMock)
        }
        widgetHelperMock = mock {
            everySuspend { updateAllWidgets(any<Boolean>()) } returns Unit
        }

        platformMock = mock()

        sut = TransactionsListViewModel(
            databaseMock,
            savedStateHandleMock,
            applicationPrefsAccessorMock,
            transactionPrefsAccessorMock,
            useCasesFactoryMock,
            widgetHelperMock,
            platformMock
        )
    }

    @Test
    fun `deleteSelected should update all widgets`() = runTest {
        sut.deleteSelected()

        verifySuspend { widgetHelperMock.updateAllWidgets(false) }
    }

    @Test
    fun `setReviewType should set review state value`() {
        ReviewType.entries.forEach { value ->
            sut.setReviewType(value)

            assertEquals(value.name, savedStateHandleMock["review"])
        }
    }

    @Test
    fun `setSearchPattern should set search value`() {
        sut.setSearchPattern("123 321")

        assertEquals("123 321", savedStateHandleMock["search"])
    }

    @Test
    fun `setFilter should set filter value`() {
        TransactionFilterModeEnum.entries.forEach { value ->
            sut.setFilter(value)

            assertEquals(value.name, savedStateHandleMock["filter"])
        }
    }

    @Test
    fun `clearFilter should set filter value to None`() {
        savedStateHandleMock["filter"] = TransactionFilterModeEnum.ExcludeTransfers.name

        sut.clearFilter()

        assertEquals(TransactionFilterModeEnum.None.name, savedStateHandleMock["filter"])
    }

    @Test
    fun `clearSelectedIds should set selected_ids with empty list`() {
        savedStateHandleMock["selected_ids"] = listOf("1", "2")

        sut.clearSelectedIds()

        assertIs<List<String>>(savedStateHandleMock["selected_ids"])
        assertEquals(0, savedStateHandleMock.get<List<String>>("selected_ids")?.size)
    }

    @Test
    fun `filter should be none by default`() = runTest {
        assertEquals(TransactionFilterModeEnum.None, sut.filter.first())
    }

    @Test
    fun `hasFilter should be false by default`() {
        assertFalse(sut.hasFilter)
    }

    @Test
    fun `hasFilter should be true after setting specific filter type`() {
        TransactionFilterModeEnum.entries.filter { it != TransactionFilterModeEnum.None }
            .forEach { value ->
                sut.setFilter(value)

                assertTrue(sut.hasFilter)
            }
    }
}