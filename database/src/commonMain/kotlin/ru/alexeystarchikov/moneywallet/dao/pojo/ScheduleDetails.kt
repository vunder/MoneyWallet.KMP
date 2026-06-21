package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Embedded
import androidx.room3.Junction
import androidx.room3.Relation
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.models.TagScheduledTransaction
import kotlin.uuid.Uuid

@ColumnTypeConverters(AccountTypeTypeConverter::class)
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
        parentColumns = ["AccountCurrencyID"],
        entityColumns = ["CurrencyID"]
    )
    var currency: Currency = Currency(),

    @Relation(
        parentColumns = ["ScheduleID"],
        entityColumns = ["Id"],
        associateBy = Junction(
            value = TagScheduledTransaction::class,
            parentColumns = ["TransactionId"],
            entityColumns = ["TagId"]
        )
    )
    var tags: List<Tag> = emptyList()
)
