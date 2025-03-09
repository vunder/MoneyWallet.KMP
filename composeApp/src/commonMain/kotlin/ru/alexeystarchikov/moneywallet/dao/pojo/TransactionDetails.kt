package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation
import androidx.room.TypeConverters
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@TypeConverters(AccountTypeTypeConverter::class)
data class TransactionDetails(
    @Embedded
    val transaction: Transaction = Transaction(),

    @ColumnInfo(name = "HasSplits")
    val hasSplits: Boolean = false,

    @ColumnInfo(name = "HasLocation")
    val hasLocation: Boolean = false,

    @ColumnInfo(name = "HasImages")
    val hasImages: Boolean = false,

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
    val otherAccountType: AccountType? = null,

    @ColumnInfo(name = "AccountCurrencyID")
    val currencyId: Uuid,

    @Relation(
        parentColumn = "AccountCurrencyID",
        entityColumn = "CurrencyID"
    )
    val currency: Currency,

    @ColumnInfo(name = "Tags")
    val tags: String? = null
)
