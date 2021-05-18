package ru.alexeystarchikov.moneywallet.models

import androidx.room.*

@Entity(
    tableName = "TagTransaction",
    indices = [
        Index(name = "TagTransactionTagIndex", value = ["TagId"]),
        Index(name = "TagTransactionTransactionIndex", value = ["TransactionId"]),
        Index(name = "TagTransactionIdIndex", value = ["Id"])
    ]
)
data class TagTransaction(
    @ColumnInfo(name = "Id")
    var id: Int = 0,

    @ColumnInfo(name = "TagId")
    var tagId: Int = 0,

    @ColumnInfo(name = "TransactionId")
    var transactionId: Int = 0
) : SyncModel() {
    @Ignore
    constructor(tagId: Int, transactionId: Int) : this(0, tagId, transactionId)
}
