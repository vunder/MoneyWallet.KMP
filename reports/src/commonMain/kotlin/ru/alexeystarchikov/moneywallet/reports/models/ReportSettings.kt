package ru.alexeystarchikov.moneywallet.reports.models

enum class ReportSettings {
    Dates, Accounts, SingleAccount, Categories, Projects, Receivers, AtLeastOneProject, IncomeCategories, ExpenseCategories, TransactionConfirmStatus, ReportCurrency, ReportFrequency, AtLeastOneReceiver, SplitCategories, SeveralCategories, IncludeSubcategories, SplitProjects, Tags, AtLeastOneTag, SeveralAccounts, SplitReceivers;

    fun getInt(): Int {
        return ordinal
    }

    companion object {
        fun fromInt(value: Int): ReportSettings {
            return values()[value]
        }
    }
}
