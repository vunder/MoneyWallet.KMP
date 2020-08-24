package ru.alexeystarchikov.moneywallet.models

import androidx.room.*

@Entity(
        tableName = "BudgetProject",
        indices = [
            Index(name = "BudgetProjectBudgetIndex", value = ["ParentBudgetBudgetID"]),
            Index(name = "BudgetProjectProjectIndex", value = ["ProjectProjectID"])
        ]
)
data class BudgetProject(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "BudgetProjectID")
        var id: Int = 0,

        @ColumnInfo(name = "ParentBudgetBudgetID")
        var budgetId: Int = 0,

        @ColumnInfo(name = "ProjectProjectID")
        var projectId: Int? = null
) : SyncModel() {
    @Ignore
    constructor(projectId: Int, budgetId: Int) : this(0, budgetId, projectId)
}