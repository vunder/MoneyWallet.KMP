package ru.alexeystarchikov.moneywallet.reports.application

import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Category

class IncomeCategoriesReportCalculator(
    configuration: ReportConfiguration,
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor
): CategoriesReportCalculatorBase(configuration, database, preferenceAccessor) {
    override val defaultCategories: List<Category>
        get() = database.categoryDao.allIncome()
}