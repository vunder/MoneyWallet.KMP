package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Ignore
import androidx.room3.Index
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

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
