package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Entity(
    tableName = "TagTransaction",
    indices = [
        Index(name = "TagTransactionTagIndex", value = ["TagId"]),
        Index(name = "TagTransactionTransactionIndex", value = ["TransactionId"]),
        Index(name = "TagTransactionIdIndex", value = ["Id"])
    ]
)
data class TagTransaction(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "TagId")
    var tagId: Uuid,// = 0,

    @ColumnInfo(name = "TransactionId")
    var transactionId: Uuid// = 0
) : SyncModel() {
    @Ignore
    constructor(tagId: Uuid, transactionId: Uuid) : this(emptyGuid(), tagId, transactionId)
}
