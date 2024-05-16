package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.BeforeEach
import org.junit.Rule
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Currency

@ExperimentalCoroutinesApi
class LoanCalculatorViewModelUnitTest {
    private lateinit var viewModel: LoanCalculatorViewModel
    private lateinit var preferenceAccessor: TransactionPreferenceAccessor
    private val mainCurrency = Currency()

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()
//    private val testScope = TestScope(testDispatcher)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        val daoMock = Mockito.mock(CurrencyDao::class.java)
        Mockito.`when`(daoMock.mainCurrency()).thenReturn(flowOf(mainCurrency))
        val internalMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(internalMock.currencyDao).thenReturn(daoMock)
        Mockito.`when`(internalMock.accountDao).thenReturn(Mockito.mock(AccountDao::class.java))
        Mockito.`when`(internalMock.categoryDao).thenReturn(Mockito.mock(CategoryDao::class.java))
        Mockito.`when`(internalMock.projectDao).thenReturn(Mockito.mock(ProjectDao::class.java))
        val databaseMock = MoneyWalletDatabase(internalMock)

        preferenceAccessor = Mockito.mock(TransactionPreferenceAccessor::class.java)

        viewModel = LoanCalculatorViewModel(databaseMock, preferenceAccessor)
    }

    @Test
    fun calculation() = runTest {
        viewModel.setLoadAmount(10000.0)
        viewModel.setMonths(100)
        viewModel.setYearlyPercent(10.0)
        Assertions.assertEquals(147.78, viewModel.payment.first()!!.toDouble(), 1e-2)
        Assertions.assertEquals(4778.07, viewModel.price.first()!!.toDouble(), 1e-2)
        Assertions.assertEquals(100, viewModel.chartData.first().size)
    }
}
