package ru.alexeystarchikov.moneywallet.transactions.application

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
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
        applicationPrefsAccessorMock = mock {
            every { yearlyDashboardValuesMonthFlow } returns flowOf(1)
            every { transactionOperationsFlow } returns flowOf(TransactionOperations.None)
        }

        transactionPrefsAccessorMock = mock()

        val databaseMock = mock<IMoneyWalletDatabase> {
            every { currencyDao } returns mock {
                every { observeAll() } returns flowOf(emptyList())
            }
        }

        useCasesFactoryMock = mock {
            every { getDeleteTransactionsUseCase() } returns mock<DeleteTransactionsUseCase> {
                everySuspend { this@mock.invoke(any<List<Uuid>>()) } returns Unit
            }
        }
        widgetHelperMock = mock {
            everySuspend { updateAllWidgets(any<Boolean>()) } returns Unit
        }

        platformMock = mock()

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

        verifySuspend { widgetHelperMock.updateAllWidgets(false) }
    }
}