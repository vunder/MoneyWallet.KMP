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
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction

data class ScheduleHistoryDetails(
    @Embedded
    var schedule: HistoryScheduledTransaction,

    @Relation(
        parentColumn = "AccountAccountID",
        entityColumn = "AccountID"
    )
    var account: Account,

    @Relation(
        parentColumn = "ReceiverReceiverID",
        entityColumn = "ReceiverID"
    )
    var receiver: Receiver?,

    @Relation(
        parentColumn = "CategoryCategoryID",
        entityColumn = "CategoryID"
    )
    var category: Category?,

    @Relation(
        parentColumn = "ProjectProjectID",
        entityColumn = "ProjectID"
    )
    var project: Project?,

    @Ignore
    var currency: Currency,

    @Ignore
    var hasSplits: Boolean,

    @Relation(
        parentColumn = "OtherTransactionScheduleID",
        entityColumn = "ScheduleID"
    )
    var otherTransaction: ScheduledTransaction? = null,

    @Ignore
    var otherAccount: Account?,
    @Ignore
    var otherReceiver: Receiver?,
    @Ignore
    var otherCategory: Category?,
    @Ignore
    var otherProject: Project?
)
