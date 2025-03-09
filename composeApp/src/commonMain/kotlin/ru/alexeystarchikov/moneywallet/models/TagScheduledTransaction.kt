package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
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
    val id: Uuid,

    @ColumnInfo(name = "TagId")
    val tagId: Uuid,

    @ColumnInfo(name = "TransactionId")
    val transactionId: Uuid
) : SyncModel() {
    @Ignore
    constructor(tagId: Uuid, parentId: Uuid) : this(Uuid.new(), tagId, parentId)
}
