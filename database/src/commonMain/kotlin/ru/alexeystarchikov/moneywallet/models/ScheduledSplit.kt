package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "ScheduledSplit",
    indices = [
        Index(name = "ScheduledSplitTransactionIndex", value = ["ParentTransactionScheduleID"]),
        Index(name = "ScheduledSplitCategoryIndex", value = ["CategoryCategoryID"]),
        Index(name = "ScheduledSplitProjectIndex", value = ["ProjectProjectID"]),
        Index(name = "ScheduledSplitIdIndex", value = ["SplitID"])
    ]
)
@ColumnTypeConverters(BigDecimalTypeConverter::class)
data class ScheduledSplit(
    @PrimaryKey
    @ColumnInfo(name = "SplitID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.zero(),

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: Uuid? = null,

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: Uuid? = null,

    @ColumnInfo(name = "Memo")
    var memo: String? = null,

    @ColumnInfo(name = "ParentTransactionScheduleID")
    var transactionId: Uuid = emptyGuid()
) : SyncModel()
