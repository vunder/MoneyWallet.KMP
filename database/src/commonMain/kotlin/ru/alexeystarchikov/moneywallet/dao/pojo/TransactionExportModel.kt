package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

@Entity
@ColumnTypeConverters(
    UUIDTypeConverter::class,
    BigDecimalTypeConverter::class,
    DateTypeConverter::class
)
data class TransactionExportModel(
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
    var otherTransactionId: Uuid? = null,

    @ColumnInfo(name = "HasSplits")
    val hasSplits: Boolean = false,

    @ColumnInfo(name = "HasTags")
    val hasTags: Boolean = false,

    @ColumnInfo(name = "Latitude")
    var latitude: Double? = null,

    @ColumnInfo(name = "Longitude")
    var longitude: Double? = null,

    @ColumnInfo(name = "Accuracy")
    var accuracy: Double? = null,
)
