package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.util.*

@Entity(
    tableName = "TransactionImage",
    indices = [
        Index(
            name = "TransactionImageTransactionIndex",
            value = ["ParentTransactionTransactionID"]
        ),
        Index(name = "TransactionImageIdIndex", value = ["TransactionImageID"])
    ]
)
data class TransactionImage(
    @PrimaryKey
    @ColumnInfo(name = "TransactionImageID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentTransactionTransactionID")
    var transactionId: UUID = emptyGuid(),

    @ColumnInfo(name = "Image")
    var image: ByteArray? = null,

    @ColumnInfo(name = "Note")
    var note: String? = null
) : SyncModel()
