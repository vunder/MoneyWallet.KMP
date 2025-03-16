package ru.alexeystarchikov.moneywallet.reports.application

import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration

class ExpenseCategoriesReportCalculator(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
): CategoriesReportCalculatorBase(configuration, database, preferenceAccessor) {
    override suspend fun getDefaultCategories(): List<Category> =
        database.categoryDao.all.first().filter { !it.isIncome }
}