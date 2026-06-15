package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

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
