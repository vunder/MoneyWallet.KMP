package ru.alexeystarchikov.moneywallet.reports.application

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration

class ExpenseCategoriesReportCalculator(
    configuration: ReportConfiguration,
    database: IMoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    platform: Platform
) : CategoriesReportCalculatorBase(configuration, database, preferenceAccessor, platform) {
    override suspend fun getDefaultCategories(): List<Category> =
        database.categoryDao.all.first().filter { !it.isIncome }
}