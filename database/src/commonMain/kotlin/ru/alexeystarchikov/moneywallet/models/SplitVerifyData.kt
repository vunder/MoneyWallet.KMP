package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlin.uuid.Uuid

@Entity
@TypeConverters(UUIDTypeConverter::class)
data class SplitSumData(
    @ColumnInfo("TransactionID")
    @PrimaryKey
    var transactionId : Uuid,

    @ColumnInfo("SplitSum")
    val splitSum: Double,

    @ColumnInfo("Amount")
    val transactionAmount: Double
)
