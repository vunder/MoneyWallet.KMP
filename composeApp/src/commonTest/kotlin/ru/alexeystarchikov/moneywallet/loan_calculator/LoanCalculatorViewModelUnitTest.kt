package ru.alexeystarchikov.moneywallet.loan_calculator

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.toDouble
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.services.TimeService
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LoanCalculatorViewModelUnitTest {
    private lateinit var preferenceAccessor: TransactionPreferenceAccessor
    private lateinit var timeService: TimeService
    private val mainCurrency = Currency(isMain = true)

    private lateinit var viewModel: LoanCalculatorViewModel

    @BeforeTest
    fun setup() {
        val daoMock = mockk<CurrencyDao> {
            every { observeAll() } returns flowOf(listOf( mainCurrency))
        }
        val internalMock = mockk<MoneyWalletDatabaseInternal> {
            every { currencyDao } returns daoMock
            every { accountDao } returns mockk<AccountDao>()
            every { categoryDao } returns mockk<CategoryDao>()
            every { projectDao } returns mockk<ProjectDao>()
        }
        val databaseMock = MoneyWalletDatabase(internalMock)

        preferenceAccessor = mockk {
            every { preserveDecimalsFlow } returns flowOf(false)
        }

        timeService = mockk()

        viewModel = LoanCalculatorViewModel(databaseMock, preferenceAccessor, timeService)
    }

    @Test
    fun calculation() = runTest {
        every { timeService.getLocalDate() } returns LocalDate(2025, 3, 27)

        viewModel.setLoadAmount(10000.0)
        viewModel.setMonths(100)
        viewModel.setYearlyPercent(10.0)

        assertEquals(147.78, viewModel.payment.first()!!.toDouble(), 1e-2)
        assertEquals(4778.07, viewModel.price.first()!!.toDouble(), 1e-2)
        assertEquals(100, viewModel.chartData.first().size)
    }
}
