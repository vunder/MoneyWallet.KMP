package ru.alexeystarchikov.moneywallet.loan_calculator

import androidx.lifecycle.SavedStateHandle
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepository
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
    private val mainCurrencyMock = Currency(isMain = true)

    private lateinit var viewModel: LoanCalculatorViewModel

    @BeforeTest
    fun setup() {
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { currencyRepo } returns mock<CurrencyRepository> {
                every { observeAll } returns flowOf(listOf(mainCurrencyMock))
                every { mainCurrency } returns MutableSharedFlow<Currency>(1).apply {
                    tryEmit(mainCurrencyMock)
                }
            }
            every { accountDao } returns mock<AccountDao>()
            every { categoryDao } returns mock<CategoryDao>()
            every { projectDao } returns mock<ProjectDao>()
        }

        preferenceAccessor = mock {
            every { preserveDecimalsFlow } returns flowOf(false)
        }

        timeService = mock {
            every { getLocalDate() } returns LocalDate(2025, 3, 30)
        }

        viewModel = LoanCalculatorViewModel(
            databaseMock,
            preferenceAccessor,
            SavedStateHandle(),
            timeService
        )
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
