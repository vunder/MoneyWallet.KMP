package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "HistoryScheduledTransaction",
    indices = [
        Index(name = "HistoryScheduledTransactionIdIndex", value = ["HistoryScheduleID"])
    ]
)
@ColumnTypeConverters(
    DateTypeConverter::class,
    ScheduleEditHistoryTypeConverter::class,
    ScheduleTypeTypeConverter::class,
    BigDecimalTypeConverter::class
)
data class HistoryScheduledTransaction(
    @PrimaryKey
    @ColumnInfo(name = "HistoryScheduleID")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "EditMode")
    var editMode: ScheduleEditHistory = ScheduleEditHistory.Create,

    @ColumnInfo(name = "ProcessingDate")
    var processingDate: LocalDateTime? = null,

    @ColumnInfo(name = "ParentScheduledTransactionID")
    var parentId: Uuid = emptyGuid(),

    @ColumnInfo(name = "ExecutedTransactionId")
    val executedTransactionId: Uuid? = null,

    @ColumnInfo(name = "ReceiverReceiverID")
    var receiverId: Uuid? = null,

    @ColumnInfo(name = "Date")
    var date: LocalDateTime = currentLocalDateTime(),

    @ColumnInfo(name = "AccountAccountID")
    var accountId: Uuid = emptyGuid(),

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.zero(),

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: Uuid? = null,

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: Uuid? = null,

    @ColumnInfo(name = "IsConfirmed")
    var isConfirmed: Boolean = false,

    @ColumnInfo(name = "Number")
    var number: String? = null,

    @ColumnInfo(name = "Memo")
    var memo: String? = null,

    @ColumnInfo(name = "Contact")
    var contact: String? = null,

    @ColumnInfo(name = "OtherTransactionHistoryScheduleID")
    var otherId: Uuid? = null,

    @ColumnInfo(name = "Type")
    var type: ScheduleType = ScheduleType.None,

    @ColumnInfo(name = "RepeatPeriod")
    var repeatPeriod: Int? = null,

    @ColumnInfo(name = "RepeatCount")
    var repeatCount: Int? = null,

    @ColumnInfo(name = "NextPayDate")
    var nextPayDate: LocalDateTime = currentLocalDateTime(),

    @ColumnInfo(name = "PayedCount")
    var payedCount: Int = 0,

    @ColumnInfo(name = "WorkingDaysOnly")
    var isWorkingDaysOnly: Boolean = false,

    @ColumnInfo(name = "ExecuteAutomatically")
    var isExecuteAutomatically: Boolean = false,

    @ColumnInfo(name = "GenerateNumber", defaultValue = "0")
    var isGenerateNumber: Boolean = false
) : SyncModel()
