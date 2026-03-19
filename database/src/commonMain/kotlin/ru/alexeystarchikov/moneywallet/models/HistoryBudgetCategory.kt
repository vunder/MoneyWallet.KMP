package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryBudgetCategory",
    indices = [
        Index(name = "HistoryBudgetCategoryHistoryBudgetIndex", value = ["HistoryBudgetId"]),
        Index(name = "HistoryBudgetCategoryCategoryIndex", value = ["CategoryId"]),
    ]
)
data class HistoryBudgetCategory(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: Uuid,

    @ColumnInfo(name = "HistoryBudgetId")
    val historyBudgetId: Uuid,

    @ColumnInfo(name = "CategoryId")
    val categoryId: Uuid
) : SyncModel()
