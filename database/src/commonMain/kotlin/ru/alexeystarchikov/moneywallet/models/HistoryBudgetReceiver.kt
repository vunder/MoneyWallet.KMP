package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryBudgetReceiver",
    indices = [
        Index(name = "HistoryBudgetReceiverHistoryBudgetIndex", value = ["HistoryBudgetId"]),
        Index(name = "HistoryBudgetReceiverReceiverIndex", value = ["ReceiverId"]),
    ]
)
data class HistoryBudgetReceiver(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: Uuid,

    @ColumnInfo(name = "HistoryBudgetId")
    val historyBudgetId: Uuid,

    @ColumnInfo(name = "ReceiverId")
    val receiverId: Uuid?
) : SyncModel()
