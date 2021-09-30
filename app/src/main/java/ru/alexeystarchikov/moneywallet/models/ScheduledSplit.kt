package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.math.BigDecimal
import java.util.*

@Entity(
    tableName = "ScheduledSplit",
    indices = [
        Index(name = "ScheduledSplitTransactionIndex", value = ["ParentTransactionScheduleID"]),
        Index(name = "ScheduledSplitCategoryIndex", value = ["CategoryCategoryID"]),
        Index(name = "ScheduledSplitProjectIndex", value = ["ProjectProjectID"]),
        Index(name = "ScheduledSplitIdIndex", value = ["SplitID"])
    ]
)
@TypeConverters(BigDecimalTypeConverter::class)
data class ScheduledSplit(
    @PrimaryKey
    @ColumnInfo(name = "SplitID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.ZERO,

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: UUID? = null,

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: UUID? = null,

    @ColumnInfo(name = "Memo")
    var memo: String? = null,

    @ColumnInfo(name = "ParentTransactionScheduleID")
    var transactionId: UUID = emptyGuid()
) : SyncModel()
