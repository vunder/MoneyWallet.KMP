package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "TagScheduledTransaction",
    indices = [
        Index(name = "TagScheduledTransactionTagIndex", value = ["TagId"]),
        Index(name = "TagScheduledTransactionTransactionIndex", value = ["TransactionId"])
    ]
)
data class TagScheduledTransaction(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: UUID,

    @ColumnInfo(name = "TagId")
    val tagId: UUID,

    @ColumnInfo(name = "TransactionId")
    val transactionId: UUID
) : SyncModel() {
    @Ignore
    constructor(tagId: UUID, parentId: UUID) : this(UUID.randomUUID(), tagId, parentId)
}
