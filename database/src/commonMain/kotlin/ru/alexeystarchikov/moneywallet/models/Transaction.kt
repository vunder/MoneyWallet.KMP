package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "Transaction",
    indices = [
        Index(name = "TransactionReceiverIndex", value = ["ReceiverReceiverID"]),
        Index(name = "TransactionAccountIndex", value = ["AccountAccountID"]),
        Index(name = "TransactionCategoryIndex", value = ["CategoryCategoryID"]),
        Index(name = "TransactionProjectIndex", value = ["ProjectProjectID"]),
        Index(name = "TransactionOtherTransactionIndex", value = ["OtherTransactionTransactionID"]),
        Index(name = "TransactionIdIndex", value = ["TransactionID"]),
        Index(name = "TransactionDateIndex", value = ["Date"])
    ]
)
@ColumnTypeConverters(DateTypeConverter::class, BigDecimalTypeConverter::class)
data class Transaction(
    @PrimaryKey
    @ColumnInfo(name = "TransactionID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "ReceiverReceiverID")
    var receiverId: Uuid? = null,

    @ColumnInfo(name = "Date")
    var date: LocalDateTime = currentLocalDateTime(),

    @ColumnInfo(name = "AccountAccountID")
    var accountId: Uuid = emptyGuid(),

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.zero(),

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: Uuid? = null,

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: Uuid? = null,

    @ColumnInfo(name = "IsConfirmed")
    var isConfirmed: Boolean = false,

    @ColumnInfo(name = "Number")
    var number: String? = null,

    @ColumnInfo(name = "Memo")
    var memo: String? = null,

    @ColumnInfo(name = "Contact")
    var contact: String? = null,

    @ColumnInfo(name = "OtherTransactionTransactionID")
    var otherTransactionId: Uuid? = null
) : SyncModel() {
    override fun equals(other: Any?): Boolean {
        if (super.equals(other)) return true
        other as Transaction?
        return (receiverId == other?.receiverId || receiverId != null && receiverId == other?.receiverId) &&
                date == other?.date &&
                accountId == other.accountId &&
                amount == other.amount &&
                (categoryId == other.categoryId || categoryId != null && categoryId == other.categoryId) &&
                (projectId == other.projectId || projectId != null && projectId == other.projectId) && isConfirmed == other.isConfirmed &&
                (number == other.number || number != null && number == other.number) &&
                (memo == other.memo || memo != null && memo == other.memo) &&
                (contact == other.contact || contact != null && contact == other.contact) &&
                (otherTransactionId == other.otherTransactionId || otherTransactionId != null && otherTransactionId == other.otherTransactionId)
    }

    override fun hashCode(): Int = super.hashCode()
}
