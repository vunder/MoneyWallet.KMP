package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class DynamicsInCategoriesViewModel extends CustomReportViewModel {

    @Inject
    public DynamicsInCategoriesViewModel(MoneyWalletDatabase database) {
        super(database);
    }

}
