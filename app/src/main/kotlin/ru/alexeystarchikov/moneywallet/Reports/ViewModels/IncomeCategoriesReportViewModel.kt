package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings
import ru.alexeystarchikov.moneywallet.models.Category
import javax.inject.Inject

class IncomeCategoriesReportViewModel @Inject constructor(database: MoneyWalletDatabase?) : CategoriesReportReportBase(database) {
    override fun getReportSettings(): Array<ReportSettings?>? {
        return arrayOf(
                ReportSettings.IncomeCategories, ReportSettings.SplitCategories,
                ReportSettings.Dates, ReportSettings.Accounts, ReportSettings.Receivers,
                ReportSettings.Projects, ReportSettings.TransactionConfirmStatus,
                ReportSettings.ReportCurrency, ReportSettings.ReportFrequency, ReportSettings.Tags
        )
    }

    override fun getDefaultCategories(): List<Category> {
        return database.categoryDao.allIncome()
    }
}