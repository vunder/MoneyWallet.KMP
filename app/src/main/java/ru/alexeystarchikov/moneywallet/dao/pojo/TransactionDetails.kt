package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Ignore
import androidx.room.TypeConverters
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.AccountTypeTypeConverter
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction

@TypeConverters(AccountTypeTypeConverter::class)
data class TransactionDetails(
    @Embedded
    var transaction: Transaction = Transaction(),

    @ColumnInfo(name = "HasSplits")
    var hasSplits: Boolean = false,

    @ColumnInfo(name = "HasLocation")
    var hasLocation: Boolean = false,

    @ColumnInfo(name = "HasImages")
    var hasImages: Boolean = false,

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
) {
    @Ignore
    var currency: Currency = Currency()
}
