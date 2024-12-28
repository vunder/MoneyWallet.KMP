package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Serializable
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
    @Serializable(with = UuidSerializer::class)
    @PrimaryKey
    @ColumnInfo(name = "TransactionImageID")
    var id: Uuid = emptyGuid(),

    @Serializable(with = UuidSerializer::class)
    @ColumnInfo(name = "ParentTransactionTransactionID")
    var transactionId: Uuid = emptyGuid(),

    @ColumnInfo(name = "Image")
    var image: ByteArray? = null,

    @ColumnInfo(name = "Note")
    var note: String? = null
) : SyncModel()
