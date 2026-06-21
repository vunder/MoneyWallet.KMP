package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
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
