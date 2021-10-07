package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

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
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "TagId")
    var tagId: UUID,// = 0,

    @ColumnInfo(name = "TransactionId")
    var transactionId: UUID// = 0
) : SyncModel() {
    @Ignore
    constructor(tagId: UUID, transactionId: UUID) : this(emptyGuid(), tagId, transactionId)
}
