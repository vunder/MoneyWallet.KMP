package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class ExpenseCategoriesReportReportViewModel extends CategoriesReportReportBase {

    @Inject
    public ExpenseCategoriesReportReportViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[] {
                ReportSettings.ExpenseCategories, ReportSettings.SplitCategories,
                ReportSettings.Dates, ReportSettings.Accounts, ReportSettings.Receivers,
                ReportSettings.Projects, ReportSettings.TransactionConfirmStatus,
                ReportSettings.ReportCurrency, ReportSettings.ReportFrequency, ReportSettings.Tags
        };
    }

    @Override
    protected List<Category> getDefaultCategories() {
        return database.getCategoryDao().allExpense();
    }
}
