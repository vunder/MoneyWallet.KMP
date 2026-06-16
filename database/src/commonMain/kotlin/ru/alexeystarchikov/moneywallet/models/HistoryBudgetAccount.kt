package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryBudgetAccount",
    indices = [
        Index(name = "HistoryBudgetAccountHistoryBudgetIndex", value = ["HistoryBudgetId"]),
        Index(name = "HistoryBudgetAccountAccountIndex", value = ["AccountId"]),
    ]
)
data class HistoryBudgetAccount(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: Uuid,

    @ColumnInfo(name = "HistoryBudgetId")
    val historyBudgetId: Uuid,

    @ColumnInfo(name = "AccountId")
    val accountId: Uuid
) : SyncModel()
