package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class ProjectsViewModel extends CustomReportViewModel {

    @Inject
    public ProjectsViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
