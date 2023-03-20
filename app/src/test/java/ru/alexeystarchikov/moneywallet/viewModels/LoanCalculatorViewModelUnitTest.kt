package ru.alexeystarchikov.moneywallet.viewModels

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.jupiter.api.Assertions
import org.junit.rules.TestRule
import org.mockito.Mockito
import ru.alexeystarchikov.moneywallet.MainDispatcherRule
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.models.Currency

@ExperimentalCoroutinesApi
class LoanCalculatorViewModelUnitTest {
    private lateinit var viewModel: LoanCalculatorViewModel
    private val mainCurrency = Currency()

    @get:Rule
    var rule: TestRule = MainDispatcherRule()

    @Before
    fun setup() {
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
        Assertions.assertEquals(147.78, viewModel.payment.first()!!.toDouble(), 1e-2)
        Assertions.assertEquals(4778.07, viewModel.price.first()!!.toDouble(), 1e-2)
        Assertions.assertEquals(100, viewModel.chartData.first().size)
    }
}
