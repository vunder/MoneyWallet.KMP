package ru.alexeystarchikov.moneywallet.models

import androidx.room.*

@Entity(
        tableName = "BudgetCategory",
        indices = [
            Index(name = "BudgetCategoryBudgetIndex", value = ["ParentBudgetBudgetID"]),
            Index(name = "BudgetCategoryCategoryIndex", value = ["CategoryCategoryID"])
        ]
)
data class BudgetCategory(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "BudgetCategoryID")
        var id: Int = 0,

        @ColumnInfo(name = "ParentBudgetBudgetID")
        var budgetId: Int = 0,

        @ColumnInfo(name = "CategoryCategoryID")
        var categoryId: Int = 0
) : SyncModel() {
    @Ignore
    constructor(categoryId: Int, budgetId: Int) : this(0, budgetId, categoryId)
}