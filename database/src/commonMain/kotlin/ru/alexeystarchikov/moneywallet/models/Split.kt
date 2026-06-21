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
    tableName = "Split",
    indices = [
        Index(name = "SplitTransactionIndex", value = ["ParentTransactionTransactionID"]),
        Index(name = "SplitCategoryIndex", value = ["CategoryCategoryID"]),
        Index(name = "SplitProjectIndex", value = ["ProjectProjectID"]),
        Index(name = "SplitIdIndex", value = ["SplitID"])
    ]
)
@ColumnTypeConverters(BigDecimalTypeConverter::class)
data class Split(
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

    @ColumnInfo(name = "ParentTransactionTransactionID")
    var transactionId: Uuid = emptyGuid()
) : SyncModel() {
    override fun equals(other: Any?): Boolean {
        if (super.equals(other))
            return true
        val otherSplit = other as Split? ?: return false
        return amount.compare(otherSplit.amount) == 0 &&
                categoryId == otherSplit.categoryId &&
                projectId == otherSplit.projectId &&
                memo == otherSplit.memo
    }

    override fun hashCode(): Int = super.hashCode()
}
