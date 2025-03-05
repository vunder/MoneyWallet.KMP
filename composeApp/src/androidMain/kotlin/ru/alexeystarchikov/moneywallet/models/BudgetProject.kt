package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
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
