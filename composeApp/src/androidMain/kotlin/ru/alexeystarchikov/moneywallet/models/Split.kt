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
    tableName = "Split",
    indices = [
        Index(name = "SplitTransactionIndex", value = ["ParentTransactionTransactionID"]),
        Index(name = "SplitCategoryIndex", value = ["CategoryCategoryID"]),
        Index(name = "SplitProjectIndex", value = ["ProjectProjectID"]),
        Index(name = "SplitIdIndex", value = ["SplitID"])
    ]
)
@TypeConverters(BigDecimalTypeConverter::class)
data class Split(
    @PrimaryKey
    @ColumnInfo(name = "SplitID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.ZERO,

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: Uuid? = null,

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: Uuid? = null,

    @ColumnInfo(name = "Memo")
    var memo: String? = null,

    @ColumnInfo(name = "ParentTransactionTransactionID")
    var transactionId: Uuid = emptyGuid()
) : SyncModel() {
    override fun equals(other: Any?): Boolean {
        if (super.equals(other)) return true
        val otherSplit = other as Split?
        return amount.compareTo(otherSplit?.amount) == 0 &&
                categoryId == otherSplit?.categoryId &&
                projectId == otherSplit?.projectId &&
                memo == otherSplit?.memo
    }

    override fun hashCode(): Int = super.hashCode()
}
