package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Entity(
    tableName = "BudgetProject",
    indices = [
        Index(name = "BudgetProjectBudgetIndex", value = ["ParentBudgetBudgetID"]),
        Index(name = "BudgetProjectProjectIndex", value = ["ProjectProjectID"]),
        Index(name = "BudgetProjectIdIndex", value = ["BudgetProjectID"])
    ]
)
data class BudgetProject(
    @PrimaryKey
    @ColumnInfo(name = "BudgetProjectID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetBudgetID")
    var budgetId: UUID = emptyGuid(),

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: UUID? = null
) : SyncModel() {
    @Ignore
    constructor(projectId: UUID?, budgetId: UUID) : this(emptyGuid(), budgetId, projectId)
}
