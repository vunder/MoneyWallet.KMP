package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Ignore
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction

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

    @ColumnInfo(name = "ReceiverName")
    val receiverName: String? = null,

    @ColumnInfo(name = "CategoryName")
    val categoryName: String? = null,

    @ColumnInfo(name = "ProjectName")
    val projectName: String? = null,

    @ColumnInfo(name = "OtherAccountName")
    val otherAccountName: String? = null,
) {
    @Ignore
    var currency: Currency = Currency()
}
