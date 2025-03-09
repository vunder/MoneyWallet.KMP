package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation
import androidx.room.TypeConverters
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.TagScheduledTransaction
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@TypeConverters(AccountTypeTypeConverter::class)
data class ScheduleDetails(
    @Embedded
    val transaction: ScheduledTransaction = ScheduledTransaction(),

    @ColumnInfo(name = "HasSplits")
    val hasSplits: Boolean = false,

    @ColumnInfo(name = "AccountName")
    val accountName: String? = null,

    @ColumnInfo(name = "AccountType")
    val accountType: AccountType = AccountType.Cash,

    @ColumnInfo(name = "ReceiverName")
    val receiverName: String? = null,

    @ColumnInfo(name = "CategoryName")
    val categoryName: String? = null,

    @ColumnInfo(name = "ProjectName")
    val projectName: String? = null,

    @ColumnInfo(name = "OtherAccountName")
    val otherAccountName: String? = null,

    @ColumnInfo(name = "OtherAccountType")
    val otherAccountType: AccountType = AccountType.Cash,

    @ColumnInfo(name = "AccountCurrencyID")
    val currencyID: Uuid,

    @Relation(
        parentColumn = "AccountCurrencyID",
        entityColumn = "CurrencyID"
    )
    val currency: Currency,

    @Relation(
        parentColumn = "ScheduleID",
        entityColumn = "Id",
        associateBy = Junction(
            value = TagScheduledTransaction::class,
            parentColumn = "TransactionId",
            entityColumn = "TagId"
        )
    )
    val tags: List<Tag>
)
