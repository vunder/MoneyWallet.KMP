package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import android.app.Application;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class TagsReportViewModel extends CustomReportViewModel {
    @Inject
    TagsReportViewModel(Application application, MoneyWalletDatabase database) {
        super(application, database);
    }

    @Override
    void updateInternal() {
    }

    @Override
    public ReportSettings[] GetReportSettings() {
        return new ReportSettings[]{
                ReportSettings.Dates, ReportSettings.ReportFrequency, ReportSettings.Tags,
                ReportSettings.Accounts, ReportSettings.Receivers, ReportSettings.Categories,
                ReportSettings.Projects, ReportSettings.TransactionConfirmStatus,
                ReportSettings.ReportCurrency
        };
    }

    @Override
    public boolean hasBarView() {
        return true;
    }

    @Override
    public boolean hasListView() {
        return true;
    }
}
