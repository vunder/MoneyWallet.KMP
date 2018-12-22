package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class ExpenseCategoriesViewModel extends CustomReportViewModel {

    @Inject
    ExpenseCategoriesViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[] {
                ReportSettings.ExpenseCategories, ReportSettings.ReportFrequency,
                ReportSettings.Dates, ReportSettings.Accounts, ReportSettings.Receivers,
                ReportSettings.Projects, ReportSettings.TransactionConfirmStatus,
                ReportSettings.ReportCurrency
        };
    }

    @Override
    public boolean hasLineView() {
        return true;
    }
}
