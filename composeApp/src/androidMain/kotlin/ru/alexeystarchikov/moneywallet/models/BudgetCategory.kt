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
    tableName = "BudgetCategory",
    indices = [
        Index(name = "BudgetCategoryBudgetIndex", value = ["ParentBudgetBudgetID"]),
        Index(name = "BudgetCategoryCategoryIndex", value = ["CategoryCategoryID"]),
        Index(name = "BudgetCategoryIdIndex", value = ["BudgetCategoryID"])
    ]
)
data class BudgetCategory(
    @PrimaryKey
    @ColumnInfo(name = "BudgetCategoryID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetBudgetID")
    var budgetId: Uuid,// = 0,

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: Uuid// = 0
) : SyncModel()
