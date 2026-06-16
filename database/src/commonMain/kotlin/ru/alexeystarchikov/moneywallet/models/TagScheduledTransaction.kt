package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Ignore
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.Uuid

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
