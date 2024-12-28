package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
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
