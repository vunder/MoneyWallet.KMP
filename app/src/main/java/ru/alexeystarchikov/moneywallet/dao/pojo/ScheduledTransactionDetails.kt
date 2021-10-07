package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.Embedded
import androidx.room.Ignore
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.*

class ScheduledTransactionDetails {
    @Embedded
    lateinit var transaction: ScheduledTransaction

    @Relation(
        parentColumn = "AccountAccountID",
        entityColumn = "AccountID"
    )
    var account: Account? = null

    @Relation(
        parentColumn = "ReceiverReceiverID",
        entityColumn = "ReceiverID"
    )
    var receiver: Receiver? = null

    @Relation(
        parentColumn = "CategoryCategoryID",
        entityColumn = "CategoryID"
    )
    var category: Category? = null

    @Relation(
        parentColumn = "ProjectProjectID",
        entityColumn = "ProjectID"
    )
    var project: Project? = null

//    @Relation(
//        parentColumn = "AccountAccountID",
//        entityColumn = "CurrencyID",
//        associateBy = Junction(
//            Account::class,
//            parentColumn = "AccountID",
//            entityColumn = "CurrencyCurrencyID"
//        )
//    )
    @Ignore
    var currency: Currency? = null

    @Ignore
    var rate = 1.0

    @Ignore
    var hasSplits = false

    @Relation(
        parentColumn = "OtherTransactionScheduleID",
        entityColumn = "ScheduleID"
    )
    var otherTransaction: ScheduledTransaction? = null

    @Ignore
    var otherAccount: Account? = null
    @Ignore
    var otherReceiver: Receiver? = null
    @Ignore
    var otherCategory: Category? = null
    @Ignore
    var otherProject: Project? = null
}
