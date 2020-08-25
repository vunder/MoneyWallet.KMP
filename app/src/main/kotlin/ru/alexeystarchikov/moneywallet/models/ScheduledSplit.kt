package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import java.math.BigDecimal

@Entity(
        tableName = "ScheduledSplit",
        indices = [
            Index(name = "ScheduledSplitTransactionIndex", value = ["ParentTransactionScheduleID"]),
            Index(name = "ScheduledSplitCategoryIndex", value = ["CategoryCategoryID"]),
            Index(name = "ScheduledSplitProjectIndex", value = ["ProjectProjectID"])
        ]
)
@TypeConverters(BigDecimalTypeConverter::class)
data class ScheduledSplit(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "SplitID")
        var id: Int = 0,

        @ColumnInfo(name = "Amount")
        var amount: BigDecimal = BigDecimal.ZERO,

        @ColumnInfo(name = "ProjectProjectID")
        var projectId: Int? = null,

        @ColumnInfo(name = "CategoryCategoryID")
        var categoryId: Int? = null,

        @ColumnInfo(name = "Memo")
        var memo: String? = null,

        @ColumnInfo(name = "ParentTransactionScheduleID")
        var transactionId: Int = 0
) : SyncModel()