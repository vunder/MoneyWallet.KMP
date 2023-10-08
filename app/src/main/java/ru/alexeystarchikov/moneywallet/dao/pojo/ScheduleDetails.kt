package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation
import androidx.room.TypeConverters
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.util.UUID

@Immutable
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
    val currencyID: UUID,

    @Relation(
        parentColumn = "AccountCurrencyID",
        entityColumn = "CurrencyID"
    )
    val currency: Currency,
)
