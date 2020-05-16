package ru.alexeystarchikov.moneywallet.Reports.Models;

public enum ReportSettings {

    Dates,
    Accounts,
    @Deprecated
    SingleAccount,
    Categories,
    Projects,
    Receivers,
    AtLeastOneProject,
    IncomeCategories,
    ExpenseCategories,
    TransactionConfirmStatus,
    ReportCurrency,
    ReportFrequency,
    AtLeastOneReceiver,
    SplitCategories,
    SeveralCategories,
    IncludeSubcategories,
    SplitProjects,
    Tags,
    AtLeastOneTag,
    SeveralAccounts;

    public int getInt() {
        return ordinal();
    }

    public static ReportSettings fromInt(int  value) {
        return ReportSettings.values()[value];
    }

}
