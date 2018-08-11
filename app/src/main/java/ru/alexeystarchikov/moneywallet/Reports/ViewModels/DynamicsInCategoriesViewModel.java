package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class DynamicsInCategoriesViewModel extends CustomReportViewModel {

    @Inject
    public DynamicsInCategoriesViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[] {
                ReportSettings.SeveralCategories, ReportSettings.IncludeSubcategories,
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency
        };
    }

}
