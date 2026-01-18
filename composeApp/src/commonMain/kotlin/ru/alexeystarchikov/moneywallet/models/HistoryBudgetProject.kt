package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryBudgetProject",
//    indices = [
//        Index(name = "BudgetProjectBudgetIndex", value = ["ParentBudgetBudgetID"]),
//        Index(name = "BudgetProjectProjectIndex", value = ["ProjectProjectID"]),
//        Index(name = "BudgetProjectIdIndex", value = ["BudgetProjectID"])
//    ]
)
data class HistoryBudgetProject(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: Uuid,

    @ColumnInfo(name = "HistoryBudgetId")
    val historyBudgetId: Uuid,

    @ColumnInfo(name = "ProjectId")
    val projectId: Uuid?
) : SyncModel()
