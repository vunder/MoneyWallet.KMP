package ru.alexeystarchikov.moneywallet.models

import android.os.Parcelable
import androidx.room.*
import kotlinx.android.parcel.Parcelize
import ru.alexeystarchikov.moneywallet.StringUtils
import java.math.BigDecimal

@Parcelize
@Entity(
        tableName = "Split",
        indices = [
            Index(name = "SplitTransactionIndex", value = ["ParentTransactionTransactionID"]),
            Index(name = "SplitCategoryIndex", value = ["CategoryCategoryID"]),
            Index(name = "SplitProjectIndex", value = ["ProjectProjectID"])
        ]
)
@TypeConverters(BigDecimalTypeConverter::class)
data class Split(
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

        @ColumnInfo(name = "ParentTransactionTransactionID")
        var transactionId: Int = 0
) : SyncModel(), Parcelable {
    override fun equals(other: Any?): Boolean {
        if (super.equals(other)) return true
        val otherSplit = other as Split?
        return amount.compareTo(otherSplit?.amount) == 0 &&
                categoryId == otherSplit?.categoryId &&
                projectId == otherSplit?.projectId &&
                !StringUtils.textChanged(memo, otherSplit?.memo)
    }

    override fun hashCode(): Int = super.hashCode()
}