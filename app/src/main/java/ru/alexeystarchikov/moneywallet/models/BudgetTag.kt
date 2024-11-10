package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid

@Entity(tableName = "BudgetTag")
data class BudgetTag(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ParentBudgetId")
    var budgetId: Uuid,// = 0,

    @ColumnInfo(name = "TagId")
    var tagId: Uuid// = 0
) : SyncModel()
