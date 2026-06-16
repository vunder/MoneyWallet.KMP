package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.TypeConverters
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
