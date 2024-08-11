package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import dagger.hilt.android.lifecycle.HiltViewModel
import ru.alexeystarchikov.moneywallet.Reports.domain.ReportConfigLoader
import ru.alexeystarchikov.moneywallet.Reports.models.ReportSettings
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Category
import javax.inject.Inject

@HiltViewModel
class IncomeCategoriesReportViewModel @Inject constructor(
    database: MoneyWalletDatabase,
    preferenceAccessor: TransactionPreferenceAccessor,
    configLoader: ReportConfigLoader
) : CategoriesReportReportBase(database, preferenceAccessor, configLoader), ReportItemTransaction {
    override fun getReportSettings(): Array<ReportSettings> {
        return arrayOf(
            ReportSettings.IncomeCategories, ReportSettings.SplitCategories,
            ReportSettings.Dates, ReportSettings.Accounts, ReportSettings.Receivers,
            ReportSettings.Projects, ReportSettings.TransactionConfirmStatus,
            ReportSettings.ReportCurrency, ReportSettings.ReportFrequency, ReportSettings.Tags
        )
    }

    override val defaultCategories: List<Category>
        get() = database.categoryDao.allIncome()
}
