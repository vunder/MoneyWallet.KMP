package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryBudgetCategory",
//    indices = [
//        Index(name = "BudgetCategoryBudgetIndex", value = ["ParentBudgetBudgetID"]),
//        Index(name = "BudgetCategoryCategoryIndex", value = ["CategoryCategoryID"]),
//        Index(name = "BudgetCategoryIdIndex", value = ["BudgetCategoryID"])
//    ]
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
