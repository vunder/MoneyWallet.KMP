package ru.alexeystarchikov.moneywallet.models

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import kotlinx.parcelize.Parcelize

@Parcelize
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
    @ColumnInfo(name = "TransactionImageID")
    var id: Int = 0,

    @ColumnInfo(name = "ParentTransactionTransactionID")
    var transactionId: Int = 0,

    @ColumnInfo(name = "Image")
    var image: ByteArray? = null,

    @ColumnInfo(name = "Note")
    var note: String? = null
) : SyncModel(), Parcelable
