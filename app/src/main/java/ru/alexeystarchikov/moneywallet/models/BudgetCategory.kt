package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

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
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetBudgetID")
    var budgetId: UUID,// = 0,

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: UUID// = 0
) : SyncModel() {
    @Ignore
    constructor(categoryId: UUID, budgetId: UUID) : this(emptyGuid(), budgetId, categoryId)
}
