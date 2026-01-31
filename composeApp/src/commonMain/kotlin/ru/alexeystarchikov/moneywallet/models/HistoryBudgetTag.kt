package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryBudgetTag",
    indices = [
        Index(name = "HistoryBudgetTagHistoryBudgetIndex", value = ["HistoryBudgetId"]),
        Index(name = "HistoryBudgetTagTagIndex", value = ["TagId"]),
    ]
)
data class HistoryBudgetTag(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: Uuid,

    @ColumnInfo(name = "HistoryBudgetId")
    val historyBudgetId: Uuid,

    @ColumnInfo(name = "TagId")
    val tagId: Uuid
) : SyncModel()
