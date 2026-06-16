package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryBudgetProject",
    indices = [
        Index(name = "HistoryBudgetProjectHistoryBudgetIndex", value = ["HistoryBudgetId"]),
        Index(name = "HistoryBudgetProjectProjectIndex", value = ["ProjectId"]),
    ]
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
