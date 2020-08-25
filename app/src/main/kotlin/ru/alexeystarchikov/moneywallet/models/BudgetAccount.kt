package ru.alexeystarchikov.moneywallet.models

import androidx.room.*

@Entity(
        tableName = "BudgetAccount",
        indices = [
            Index(name = "BudgetAccountBudgetIndex", value = ["ParentBudgetBudgetID"]),
            Index(name = "BudgetAccountAccountIndex", value = ["AccountAccountID"])
        ]
)
data class BudgetAccount(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "BudgetAccountID")
        var id: Int = 0,

        @ColumnInfo(name = "ParentBudgetBudgetID")
        var budgetId: Int = 0,

        @ColumnInfo(name = "AccountAccountID")
        var accountId: Int = 0
) : SyncModel() {
    @Ignore
    constructor(accountId: Int, budgetId: Int) : this(id = 0, accountId = accountId, budgetId = budgetId)
}