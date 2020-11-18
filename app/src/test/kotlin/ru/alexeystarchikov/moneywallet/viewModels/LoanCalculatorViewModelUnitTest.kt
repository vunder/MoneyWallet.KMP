package ru.alexeystarchikov.moneywallet.viewModels

import android.app.Application
import android.content.SharedPreferences
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.preference.PreferenceManager
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.jupiter.api.Assertions
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.powermock.api.mockito.PowerMockito
import org.powermock.core.classloader.annotations.PrepareForTest
import org.powermock.modules.junit4.PowerMockRunner
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Currency

@RunWith(PowerMockRunner::class)
@PrepareForTest(MoneyWalletDatabase::class, PreferenceManager::class)
class LoanCalculatorViewModelUnitTest {
    private var viewModel: LoanCalculatorViewModel? = null
    private val mainCurrency = Currency()

    @Rule
    var rule: TestRule = InstantTaskExecutorRule()
    @Before
    fun setup() {
        val applicationMock = Mockito.mock(Application::class.java)
        val daoMock = Mockito.mock(CurrencyDao::class.java)
        Mockito.`when`(daoMock.mainCurrency).thenReturn(mainCurrency)
        val internalMock = Mockito.mock(MoneyWalletDatabaseInternal::class.java)
        Mockito.`when`(internalMock.currencyDao).thenReturn(daoMock)
        val databaseMock = MoneyWalletDatabase(internalMock)
        val preferences = Mockito.mock(SharedPreferences::class.java)
        PowerMockito.mockStatic(PreferenceManager::class.java)
        Mockito.`when`(PreferenceManager.getDefaultSharedPreferences(applicationMock)).thenReturn(preferences)
        Mockito.`when`(preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)).thenReturn(true)
        viewModel = LoanCalculatorViewModel(databaseMock, applicationMock)
    }

    @Test
    fun calculation() {
        viewModel!!.setLoadAmount(10000.0)
        viewModel!!.setMonths(100)
        viewModel!!.setYearlyPercent(10.0)
        Assertions.assertEquals(147.78, viewModel!!.payment, 1e-2)
        Assertions.assertEquals(4778.0, viewModel!!.price, 1e-0)
        Assertions.assertEquals(100, viewModel!!.getChartData().size)
    }
}
