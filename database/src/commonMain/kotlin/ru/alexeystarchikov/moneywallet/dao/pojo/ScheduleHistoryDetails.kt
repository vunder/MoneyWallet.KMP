package ru.alexeystarchikov.moneywallet.dao.pojo

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Embedded
import androidx.room3.Relation
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTag
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.Receiver
import kotlin.uuid.Uuid

@ColumnTypeConverters(DateTypeConverter::class)
data class ScheduleHistoryDetails(
    @Embedded
    val schedule: HistoryScheduledTransaction,

    @Relation(
        parentColumns = ["AccountAccountID"],
        entityColumns = ["AccountID"]
    )
    val account: Account,

    @Relation(
        parentColumns = ["ReceiverReceiverID"],
        entityColumns = ["ReceiverID"]
    )
    val receiver: Receiver?,

    @Relation(
        parentColumns = ["CategoryCategoryID"],
        entityColumns = ["CategoryID"]
    )
    val category: Category?,

    @Relation(
        parentColumns = ["ProjectProjectID"],
        entityColumns = ["ProjectID"]
    )
    val project: Project?,

    @ColumnInfo(name = "AccountCurrencyID")
    val currencyId: Uuid,

    @Relation(
        parentColumns = ["AccountCurrencyID"],
        entityColumns = ["CurrencyID"]
    )
    val currency: Currency,

    @ColumnInfo(name = "HasSplits")
    val hasSplits: Boolean,

    @Relation(
        parentColumns = ["HistoryScheduleID"],
        entityColumns = ["ParentTransactionHistoryScheduleID"]
    )
    val splits: List<HistoryScheduledSplit>,

    @Relation(
        parentColumns = ["OtherTransactionHistoryScheduleID"],
        entityColumns = ["HistoryScheduleID"]
    )
    val otherTransaction: HistoryScheduledTransaction?,

    @Relation(
        parentColumns = ["OtherAccountID"],
        entityColumns = ["AccountID"]
    )
    val otherAccount: Account?,

    @Relation(
        entity = HistoryScheduledTag::class,
        parentColumns = ["HistoryScheduleID"],
        entityColumns = ["TransactionId"],
        projection = ["Tag"]
    )
    val tags: List<String>,

    @ColumnInfo(name = "PreviousHistoryScheduleID")
    val previousHistoryId: Uuid? = null,

    /**
     * Next date set by the preceding entry; null for the first one.
     * Postpones, and edits that kept a postponed date, count as preceding entries only for edits: an execution keeps the date it was originally due.
     */
    @ColumnInfo(name = "PlannedDate")
    val plannedDate: LocalDateTime? = null,

    /** Next date set by the preceding entry, postpones included; null for the first one. */
    @ColumnInfo(name = "DueDate")
    val dueDate: LocalDateTime? = null,

    /** Account on the other side of a transfer; null for other schedules. */
    @ColumnInfo(name = "OtherAccountID")
    val otherAccountId: Uuid? = null,

    /** The executed transaction still exists. */
    @ColumnInfo(name = "HasTransaction")
    val hasTransaction: Boolean = false
)
