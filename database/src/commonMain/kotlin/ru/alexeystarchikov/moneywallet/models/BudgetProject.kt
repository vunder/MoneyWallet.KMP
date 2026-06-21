package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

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
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetBudgetID")
    var budgetId: Uuid = emptyGuid(),

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: Uuid? = null
) : SyncModel()
