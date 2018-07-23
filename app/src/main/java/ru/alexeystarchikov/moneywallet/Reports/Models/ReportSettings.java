package ru.alexeystarchikov.moneywallet.Reports.Models;

public enum ReportSettings {

    Dates,
    Accounts,
    SingleAccount,
    Categories,
    Projects,
    Receivers,
    AtLeastOneProject,
    IncomeCategories,
    ExpenseCategories,
    TransactionConfirmStatus,
    ReportCurrency,
    DatePeriod,
    AtLeastOneReceiver,
    SplitCategories,
    SeveralCategories,
    IncludeSubcategories;

    public int getInt() {
        return ordinal();
    }

    public static ReportSettings fromInt(int  value) {
        return ReportSettings.values()[value];
    }

}
