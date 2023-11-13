package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import java.util.UUID

data class ScheduleHistoryDetails(
    @Embedded
    val schedule: HistoryScheduledTransaction = HistoryScheduledTransaction(),

    @ColumnInfo(name = "HasSplits")
    val hasSplits: Boolean = false,

    @Relation(
        parentColumn = "AccountAccountID",
        entityColumn = "AccountID"
    )
    val account: Account = Account(),

    @Relation(
        parentColumn = "ReceiverReceiverID",
        entityColumn = "ReceiverID"
    )
    val receiver: Receiver? = null,

    @Relation(
        parentColumn = "CategoryCategoryID",
        entityColumn = "CategoryID"
    )
    val category: Category? = null,

    @Relation(
        parentColumn = "ProjectProjectID",
        entityColumn = "ProjectID"
    )
    val project: Project? = null,

    @ColumnInfo(name = "AccountCurrencyID")
    val currencyId: UUID,

    @Relation(
        parentColumn = "AccountCurrencyID",
        entityColumn = "CurrencyID"
    )
    val currency: Currency,

    @Relation(
        parentColumn = "OtherTransactionHistoryScheduleID",
        entityColumn = "HistoryScheduleID"
    )
    val otherTransaction: HistoryScheduledTransaction? = null,

    @Relation(
        parentColumn = "AccountAccountID",
        entityColumn = "AccountID"
    )
    val otherAccount: Account?
)
