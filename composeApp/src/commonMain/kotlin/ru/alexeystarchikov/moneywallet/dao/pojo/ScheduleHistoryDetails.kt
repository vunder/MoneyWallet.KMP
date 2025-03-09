package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Relation
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTag
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
data class ScheduleHistoryDetails(
    @Embedded
    val schedule: HistoryScheduledTransaction,

    @Relation(
        parentColumn = "AccountAccountID",
        entityColumn = "AccountID"
    )
    val account: Account,

    @Relation(
        parentColumn = "ReceiverReceiverID",
        entityColumn = "ReceiverID"
    )
    val receiver: Receiver?,

    @Relation(
        parentColumn = "CategoryCategoryID",
        entityColumn = "CategoryID"
    )
    val category: Category?,

    @Relation(
        parentColumn = "ProjectProjectID",
        entityColumn = "ProjectID"
    )
    val project: Project?,

    @ColumnInfo(name = "AccountCurrencyID")
    val currencyId: Uuid,

    @Relation(
        parentColumn = "AccountCurrencyID",
        entityColumn = "CurrencyID"
    )
    val currency: Currency,

    @ColumnInfo(name = "HasSplits")
    val hasSplits: Boolean,

    @Relation(
        parentColumn = "HistoryScheduleID",
        entityColumn = "ParentTransactionHistoryScheduleID"
    )
    val splits: List<HistoryScheduledSplit>,

    @Relation(
        parentColumn = "OtherTransactionHistoryScheduleID",
        entityColumn = "HistoryScheduleID"
    )
    val otherTransaction: HistoryScheduledTransaction?,

    @Relation(
        parentColumn = "AccountAccountID",
        entityColumn = "AccountID"
    )
    val otherAccount: Account?,

    @Relation(
        entity = HistoryScheduledTag::class,
        parentColumn = "HistoryScheduleID",
        entityColumn = "TransactionId",
        projection = ["Tag"]
    )
    val tags: List<String>
)
