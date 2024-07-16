package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.UUID

@Entity(tableName = "BudgetTag")
data class BudgetTag(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetId")
    var budgetId: UUID,// = 0,

    @ColumnInfo(name = "TagId")
    var tagId: UUID// = 0
) : SyncModel()
