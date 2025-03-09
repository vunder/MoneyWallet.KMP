package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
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
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ParentTransactionHistoryScheduleID")
    var parentId: Uuid = emptyGuid(),

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: Uuid? = null,

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: Uuid? = null,

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.ZERO,

    @ColumnInfo(name = "Memo")
    var memo: String? = null
) : SyncModel()
