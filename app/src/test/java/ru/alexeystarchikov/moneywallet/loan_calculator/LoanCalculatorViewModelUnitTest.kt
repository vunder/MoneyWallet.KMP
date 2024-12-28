package ru.alexeystarchikov.moneywallet.loan_calculator

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.every
import io.mockk.mockk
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
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.loanCalculator.application.LoanCalculatorViewModel
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.uuid.ExperimentalUuidApi

@ExperimentalCoroutinesApi
@ExperimentalUuidApi
class LoanCalculatorViewModelUnitTest {
    private lateinit var viewModel: LoanCalculatorViewModel
    private lateinit var preferenceAccessor: TransactionPreferenceAccessor
    private val mainCurrency = Currency(isMain = true)

    @get:Rule
    var rule = InstantTaskExecutorRule()

    private val testDispatcher = UnconfinedTestDispatcher()
//    private val testScope = TestScope(testDispatcher)

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(testDispatcher)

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

        preferenceAccessor = mockk<TransactionPreferenceAccessor> {
            every { preserveDecimalsFlow } returns flowOf(false)
        }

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
