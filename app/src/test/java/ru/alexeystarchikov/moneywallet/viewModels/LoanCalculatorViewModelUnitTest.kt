package ru.alexeystarchikov.moneywallet.viewModels

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.jupiter.api.Assertions
import org.junit.rules.TestRule
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

@ExperimentalCoroutinesApi
class LoanCalculatorViewModelUnitTest {
    private lateinit var viewModel: LoanCalculatorViewModel
    private val mainCurrency = Currency()

    @Rule
    var rule: TestRule = InstantTaskExecutorRule()

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        val daoMock = Mockito.mock(CurrencyDao::class.java)
        Mockito.`when`(daoMock.mainCurrency()).thenReturn(flowOf(mainCurrency))
        val internalMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(internalMock.currencyDao).thenReturn(daoMock)
        val databaseMock = MoneyWalletDatabase(internalMock)

        viewModel = LoanCalculatorViewModel(databaseMock)
    }

    @Test
    fun calculation() = runTest {
        viewModel.setLoadAmount(10000.0)
        viewModel.setMonths(100)
        viewModel.setYearlyPercent(10.0)
        Assertions.assertEquals(BigDecimal.valueOf(147.78), viewModel.payment.first())
        Assertions.assertEquals(BigDecimal.valueOf(4778.0), viewModel.price.first())
        Assertions.assertEquals(100, viewModel.chartData.first().size)
    }
}
