package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class ReceiversViewModel extends CustomReportViewModel {

    @Inject
    public ReceiversViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[] {
                ReportSettings.AtLeastOneReceiver, ReportSettings.Dates, ReportSettings.Accounts,
                ReportSettings.Categories, ReportSettings.Projects,
                ReportSettings.TransactionConfirmStatus, ReportSettings.ReportCurrency
        };
    }

}
