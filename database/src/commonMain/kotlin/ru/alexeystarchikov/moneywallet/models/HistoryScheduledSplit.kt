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
    tableName = "HistoryScheduledSplit",
    indices = [
        Index(name = "HistoryScheduledSplitIdIndex", value = ["HistorySplitID"])
    ]
)
@ColumnTypeConverters(BigDecimalTypeConverter::class)
data class HistoryScheduledSplit(
    @PrimaryKey
    @ColumnInfo(name = "HistorySplitID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ParentTransactionHistoryScheduleID")
    var parentId: Uuid = emptyGuid(),

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: Uuid? = null,

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: Uuid? = null,

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.zero(),

    @ColumnInfo(name = "Memo")
    var memo: String? = null
) : SyncModel()
