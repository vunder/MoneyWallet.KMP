package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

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
