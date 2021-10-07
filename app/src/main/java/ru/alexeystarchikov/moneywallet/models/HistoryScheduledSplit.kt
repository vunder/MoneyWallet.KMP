package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.math.BigDecimal
import java.util.*

@Entity(
    tableName = "HistoryScheduledSplit",
    indices = [
        Index(name = "HistoryScheduledSplitIdIndex", value = ["HistorySplitID"])
    ]
)
@TypeConverters(BigDecimalTypeConverter::class)
data class HistoryScheduledSplit(
    @PrimaryKey
    @ColumnInfo(name = "HistorySplitID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "ParentTransactionHistoryScheduleID")
    var parentId: UUID = emptyGuid(),

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: UUID? = null,

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: UUID? = null,

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.ZERO,

    @ColumnInfo(name = "Memo")
    var memo: String? = null
) : SyncModel()
