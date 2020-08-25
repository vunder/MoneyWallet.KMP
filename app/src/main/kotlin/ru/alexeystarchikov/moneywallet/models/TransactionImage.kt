package ru.alexeystarchikov.moneywallet.models

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.android.parcel.Parcelize

@Parcelize
@Entity(
        tableName = "TransactionImage",
        indices = [Index(name = "TransactionImageTransactionIndex", value = ["ParentTransactionTransactionID"])]
)
data class TransactionImage(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "TransactionImageID")
        var id: Int = 0,

        @ColumnInfo(name = "ParentTransactionTransactionID")
        var transactionId: Int = 0,

        @ColumnInfo(name = "Image")
        var image: ByteArray? = null,

        @ColumnInfo(name = "Note")
        var note: String? = null
) : SyncModel(), Parcelable