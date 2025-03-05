package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Entity(
    tableName = "HistoryScheduledTag"
)
@TypeConverters(BigDecimalTypeConverter::class)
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
