package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.math.BigDecimal

@Entity(tableName = "HistoryScheduledSplit")
@TypeConverters(BigDecimalTypeConverter::class)
data class HistoryScheduledSplit(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "HistorySplitID")
        var id: Int = 0,

        @ColumnInfo(name = "ParentTransactionHistoryScheduleID")
        var parentId: Int = 0,

        @ColumnInfo(name = "CategoryCategoryID")
        var categoryId: Int? = null,

        @ColumnInfo(name = "ProjectProjectID")
        var projectId: Int? = null,

        @ColumnInfo(name = "Amount")
        var amount: BigDecimal = BigDecimal.ZERO,

        @ColumnInfo(name = "Memo")
        var memo: String? = null
) : SyncModel()