package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Currency;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Reports.Models.ChartItem;
import ru.alexeystarchikov.moneywallet.Reports.Models.ReportSettings;

public class ProjectsViewModel extends CustomReportViewModel {

    @Inject
    ProjectsViewModel(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    void updateInternal() {
        if (!mDatabase.getTransactionDao().hasTransaction())
            return;

        //Projects
        int[] projectIds = mConfiguration.getProjects();
        List<Project> projects;
        if (projectIds == null) {
            projects = mDatabase.getProjectDao().all();
        } else {
            projects = new ArrayList<>();
            for (int projectId : projectIds) {
                Project project = mDatabase.getProjectDao().get(projectId);
                if (project != null) {
                    projects.add(project);
                }
            }
        }
        boolean splitProjects = mConfiguration.splitProjects();
        //Date range
        Date[] dates = new Date[2];
        if (!mConfiguration.isAllTheTime(this.getDateRange())) {
            mConfiguration.getDateRange(dates, this.getDateRange());
        } else {
            getAllDateRange(dates);
        }
        //Currency
        int currencyId = mConfiguration.getCurrencyId();
        Currency currency = currencyId > -1
                ? mDatabase.getCurrencyDao().get(currencyId)
                : mDatabase.getCurrencyDao().getMainCurrency();

        StringBuilder transactionsConditions = new StringBuilder("\"Transaction\".ProjectProjectID=?");
        if (!mConfiguration.isAllTheTime(this.getDateRange())) {
            transactionsConditions.append(" AND (\"Transaction\".Date>=?) AND (\"Transaction\".Date<?)");
        }
        transactionsConditions.append(" AND (\"Transaction\".OtherTransactionTransactionID IS NULL)");
        applyAccountsFilter(transactionsConditions);
        applyReceiversFilter(transactionsConditions);
        applyCategoriesFilter(transactionsConditions);
        applyConfirmationFilter(transactionsConditions);
        transactionsConditions.append(" AND ((SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=TransactionID)=0)");


        List<ChartItem> item = new ArrayList<>();
    }

    @Override
    public boolean hasListView() {
        return true;
    }

    @Override
    public boolean hasPieView() {
        return true;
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
