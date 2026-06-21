package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryScheduledTag"
)
@ColumnTypeConverters(BigDecimalTypeConverter::class)
data class HistoryScheduledTag(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: Uuid,

    @ColumnInfo(name = "TransactionId")
    val transactionId: Uuid,

    // History would store a tag value in order to keep history independent from Tags table
    @ColumnInfo(name = "Tag")
    val tag: String
) : SyncModel()
