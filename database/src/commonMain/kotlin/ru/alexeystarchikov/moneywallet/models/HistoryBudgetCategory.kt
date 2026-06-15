package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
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
