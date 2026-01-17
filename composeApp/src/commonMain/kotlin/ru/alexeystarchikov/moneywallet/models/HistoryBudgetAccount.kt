package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryBudgetAccount",
//    indices = [
//        Index(name = "BudgetAccountBudgetIndex", value = ["ParentBudgetBudgetID"]),
//        Index(name = "BudgetAccountAccountIndex", value = ["AccountAccountID"]),
//        Index(name = "BudgetAccountIdIndex", value = ["BudgetAccountID"])
//    ]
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
