package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.math.BigDecimal
import java.util.*

@Entity(
    tableName = "HistoryScheduledTransactionTag"
)
@TypeConverters(BigDecimalTypeConverter::class)
data class HistoryScheduledTransactionTag(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: UUID,

    @ColumnInfo(name = "TransactionId")
    val transactionId: UUID,

    // History would store a tag value in order to keep history independent from Tags table
    @ColumnInfo(name = "Tag")
    val tag: String
) : SyncModel()
