package ru.alexeystarchikov.moneywallet.Reports.application

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.Reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportCalculator
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.util.Date
import javax.inject.Inject

@HiltViewModel
class ReportSettingsViewModel @Inject constructor(
    private val database: MoneyWalletDatabase
) : ViewModel() {
    private lateinit var _configuration: ReportConfiguration
    private lateinit var _calculator: ReportCalculator

    fun setConfiguration(config: ReportConfiguration, calculator: ReportCalculator) {
        _configuration = config
        _calculator = calculator
    }

    val allAccounts = database.accountRepo.all
    val allCategories = database.categoryDao.getStructured()
    val allProjects = database.projectDao.getStructured()
    val allReceivers = database.receiverDao.all
    val allCurrencies = database.currencyRepo.observeAll
    val mainCurrency = database.currencyRepo.mainCurrency
    val allTags = database.tagDao.allFlow()

    fun getDates(): Array<Date> {
        val dates = Array(2) { Date() }
        _configuration.getDateRange(dates, _calculator.defaultDateRange)
        return dates
    }
}