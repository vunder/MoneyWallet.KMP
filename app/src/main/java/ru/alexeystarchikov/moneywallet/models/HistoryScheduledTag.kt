package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import java.util.*

@Entity(
    tableName = "HistoryScheduledTag"
)
@TypeConverters(BigDecimalTypeConverter::class)
data class HistoryScheduledTag(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: UUID,

    @ColumnInfo(name = "TransactionId")
    val transactionId: UUID,

    // History would store a tag value in order to keep history independent from Tags table
    @ColumnInfo(name = "Tag")
    val tag: String
) : SyncModel()
