package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlin.uuid.Uuid

@Entity
@ColumnTypeConverters(UUIDTypeConverter::class)
data class SplitSumData(
    @ColumnInfo("TransactionID")
    @PrimaryKey
    var transactionId : Uuid,

    @ColumnInfo("SplitSum")
    val splitSum: Double,

    @ColumnInfo("Amount")
    val transactionAmount: Double
)
