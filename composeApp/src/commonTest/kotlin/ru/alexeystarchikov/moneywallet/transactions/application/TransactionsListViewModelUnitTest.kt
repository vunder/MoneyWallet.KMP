package ru.alexeystarchikov.moneywallet.transactions.application

import androidx.lifecycle.SavedStateHandle
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.WidgetHelper
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsUseCasesFactory
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.uuid.Uuid

class TransactionsListViewModelUnitTest {
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var useCasesFactoryMock: TransactionsUseCasesFactory
    private lateinit var widgetHelperMock: WidgetHelper
    private lateinit var platformMock: Platform
    private lateinit var sut: TransactionsListViewModel

    @BeforeTest
    fun setup() {
        applicationPrefsAccessorMock = mockk {
            every { yearlyDashboardValuesMonthFlow } returns flowOf(1)
            every { transactionOperationsFlow } returns flowOf(TransactionOperations.None)
        }

        transactionPrefsAccessorMock = mockk()

        val dbMock = mockk<MoneyWalletDatabaseInternal> {
            every { currencyDao } returns mockk {
                every { observeAll() } returns flowOf(emptyList())
            }
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        useCasesFactoryMock = mockk {
            every { getDeleteTransactionsUseCase() } returns mockk<DeleteTransactionsUseCase> {
                coJustRun { this@mockk.invoke(any<List<Uuid>>()) }
            }
        }
        widgetHelperMock = mockk {
            coJustRun { updateAllWidgets(any<Boolean>()) }
        }

        platformMock = mockk()

        sut = TransactionsListViewModel(
            databaseMock,
            SavedStateHandle(),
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

        coVerify { widgetHelperMock.updateAllWidgets(false) }
    }
}