package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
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
