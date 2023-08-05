package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.Embedded
import androidx.room.Ignore
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver

data class ScheduleHistoryDetails(
    @Embedded
    var schedule: HistoryScheduledTransaction = HistoryScheduledTransaction(),

    @Relation(
        parentColumn = "AccountAccountID",
        entityColumn = "AccountID"
    )
    var account: Account = Account(),

    @Relation(
        parentColumn = "ReceiverReceiverID",
        entityColumn = "ReceiverID"
    )
    var receiver: Receiver? = null,

    @Relation(
        parentColumn = "CategoryCategoryID",
        entityColumn = "CategoryID"
    )
    var category: Category? = null,

    @Relation(
        parentColumn = "ProjectProjectID",
        entityColumn = "ProjectID"
    )
    var project: Project? = null,

    @Ignore
    var currency: Currency = Currency(),

    @Ignore
    var hasSplits: Boolean = false,

    @Relation(
        parentColumn = "OtherTransactionHistoryScheduleID",
        entityColumn = "HistoryScheduleID"
    )
    var otherTransaction: HistoryScheduledTransaction? = null,

    @Ignore
    var otherAccount: Account? = null,
    @Ignore
    var otherReceiver: Receiver? = null,
    @Ignore
    var otherCategory: Category? = null,
    @Ignore
    var otherProject: Project? = null
)
