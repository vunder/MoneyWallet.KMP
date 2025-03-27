package ru.alexeystarchikov.moneywallet.dataExport.domain

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

@Entity
@TypeConverters(UUIDTypeConverter::class, DateTypeConverter::class, BigDecimalTypeConverter::class)
data class ExportModel(
    @PrimaryKey
    @ColumnInfo("TransactionTransactionID")
    val id: Uuid,

    @ColumnInfo("AccountAccountID")
    val accountId: Uuid,

    @ColumnInfo("Date")
    val date: LocalDateTime,

    @ColumnInfo("Number")
    val number: String?,

    @ColumnInfo("CategoryCategoryID")
    val categoryId: Uuid,

    @ColumnInfo("ReceiverReceiverID")
    val receiverId: Uuid,

    @ColumnInfo("ProjectProjectID")
    val projectId: Uuid,

    @ColumnInfo("Amount")
    val amount: BigDecimal,

    @ColumnInfo("Memo")
    val memo: String?,

    @ColumnInfo("Contact")
    val contact: String?,

    @ColumnInfo("HasTags")
    val hasTags: Boolean,

    @ColumnInfo("Latitude")
    val latitude: Double?,

    @ColumnInfo("Longitude")
    val longitude: Double?,

    @ColumnInfo("Accuracy")
    val accuracy: Double?,

    @ColumnInfo("HasSplits")
    val hasSplits: Boolean,

    @ColumnInfo("OtherTransactionTransactionID")
    val otherId: Uuid?,

    @ColumnInfo("IsConfirmed")
    val confirmed: Boolean
)
