package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import java.math.BigDecimal
import java.util.UUID

@Entity(
    tableName = "HistoryScheduledTransaction",
    indices = [
        Index(name = "HistoryScheduledTransactionIdIndex", value = ["HistoryScheduleID"])
    ]
)
@TypeConverters(
    DateTypeConverter::class,
    ScheduleEditHistoryTypeConverter::class,
    ScheduleTypeTypeConverter::class,
    BigDecimalTypeConverter::class
)
data class HistoryScheduledTransaction(
    @PrimaryKey
    @ColumnInfo(name = "HistoryScheduleID")
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "EditMode")
    var editMode: ScheduleEditHistory = ScheduleEditHistory.Create,

    @ColumnInfo(name = "ProcessingDate")
    var processingDate: LocalDateTime? = null,

    @ColumnInfo(name = "ParentScheduledTransactionID")
    var parentId: UUID = emptyGuid(),

    @ColumnInfo(name = "ExecutedTransactionId")
    val executedTransactionId: UUID? = null,

    @ColumnInfo(name = "ReceiverReceiverID")
    var receiverId: UUID? = null,

    @ColumnInfo(name = "Date")
    var date: LocalDateTime = currentLocalDateTime(),

    @ColumnInfo(name = "AccountAccountID")
    var accountId: UUID = emptyGuid(),

    @ColumnInfo(name = "Amount")
    var amount: BigDecimal = BigDecimal.ZERO,

    @ColumnInfo(name = "CategoryCategoryID")
    var categoryId: UUID? = null,

    @ColumnInfo(name = "ProjectProjectID")
    var projectId: UUID? = null,

    @ColumnInfo(name = "IsConfirmed")
    var isConfirmed: Boolean = false,

    @ColumnInfo(name = "Number")
    var number: String? = null,

    @ColumnInfo(name = "Memo")
    var memo: String? = null,

    @ColumnInfo(name = "Contact")
    var contact: String? = null,

    @ColumnInfo(name = "OtherTransactionHistoryScheduleID")
    var otherId: UUID? = null,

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
