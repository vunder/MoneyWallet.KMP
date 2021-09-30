package ru.alexeystarchikov.moneywallet.models

import android.os.Parcelable
import androidx.room.*
import kotlinx.parcelize.Parcelize
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.math.BigDecimal
import java.util.*

@Parcelize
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
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.ZERO,

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: UUID? = null,

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: UUID? = null,

    @ColumnInfo(name = "Memo")
    var memo: String? = null,

    @ColumnInfo(name = "ParentTransactionTransactionID")
    var transactionId: UUID = emptyGuid()
) : SyncModel(), Parcelable {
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
