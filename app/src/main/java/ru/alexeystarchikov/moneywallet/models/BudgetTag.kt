package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.UUID

@Entity(
    tableName = "BudgetTag",
    indices = [
        Index(name = "BudgetTagBudgetIndex", value = ["ParentBudgetBudgetId"]),
        Index(name = "BudgetTagTagIndex", value = ["TagTagId"]),
        Index(name = "BudgetTagIdIndex", value = ["BudgetTagId"])
    ]
)
data class BudgetTag(
    @PrimaryKey
    @ColumnInfo(name = "BudgetTagId")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetBudgetId")
    var budgetId: UUID,// = 0,

    @ColumnInfo(name = "TagTagId")
    var tagId: UUID// = 0
) : SyncModel()
