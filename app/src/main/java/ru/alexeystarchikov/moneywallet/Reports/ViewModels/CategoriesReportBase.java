package ru.alexeystarchikov.moneywallet.Reports.ViewModels;

import javax.inject.Inject;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class CategoriesReportBase extends CustomReportViewModel {

    @Inject
    public CategoriesReportBase(MoneyWalletDatabase database) {
        super(database);
    }

    @Override
    public boolean hasPieView() {
        return true;
    }
}
