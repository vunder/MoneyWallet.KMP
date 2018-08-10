package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class ProjectsViewModel extends CustomReportViewModel {

    @Inject
    public ProjectsViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[] {
                ReportSettings.AtLeastOneProject, ReportSettings.Dates, ReportSettings.Accounts,
                ReportSettings.Receivers, ReportSettings.Categories,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency
        };
    }

}
