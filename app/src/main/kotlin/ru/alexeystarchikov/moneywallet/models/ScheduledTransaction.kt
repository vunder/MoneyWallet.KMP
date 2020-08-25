package ru.alexeystarchikov.moneywallet.models

import androidx.room.*
import java.math.BigDecimal
import java.util.*

@Entity(
        tableName = "ScheduledTransaction",
        indices = [
                Index(name = "ScheduledTransactionReceiverIndex", value = ["ReceiverReceiverID"]),
                Index(name = "ScheduledTransactionAccountIndex", value = ["AccountAccountID"]),
                Index(name = "ScheduledTransactionCategoryIndex", value = ["CategoryCategoryID"]),
                Index(name = "ScheduledTransactionProjectIndex", value = ["ProjectProjectID"]),
                Index(name = "ScheduledTransactionOtherTransactionIndex", value = ["OtherTransactionScheduleID"])
        ]
)
@TypeConverters(DateTypeConverter::class, ScheduleTypeTypeConverter::class, BigDecimalTypeConverter::class)
data class ScheduledTransaction(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "ScheduleID")
        var id: Int = 0,

        @ColumnInfo(name = "ReceiverReceiverID")
        var receiverId: Int? = null,

        @ColumnInfo(name = "Date")
        var date: Date = Calendar.getInstance(Locale.getDefault()).time,

        @ColumnInfo(name = "AccountAccountID")
        var accountId: Int = 0,

        @ColumnInfo(name = "Amount")
        var amount: BigDecimal = BigDecimal.ZERO,

        @ColumnInfo(name = "CategoryCategoryID")
        var categoryId: Int? = null,

        @ColumnInfo(name = "ProjectProjectID")
        var projectId: Int? = null,

        @ColumnInfo(name = "IsConfirmed")
        var isConfirmed: Boolean = false,

        @ColumnInfo(name = "Number")
        var number: String? = null,

        @ColumnInfo(name = "Memo")
        var memo: String? = null,

        @ColumnInfo(name = "Contact")
        var contact: String? = null,

        @ColumnInfo(name = "OtherTransactionScheduleID")
        var otherTransactionId: Int? = null,

        @ColumnInfo(name = "Type")
        var type: ScheduleType = ScheduleType.None,

        @ColumnInfo(name = "RepeatPeriod")
        var repeatPeriod: Int? = null,

        @ColumnInfo(name = "RepeatCount")
        var repeatCount: Int? = null,

        @ColumnInfo(name = "NextPayDate")
        var nextPayDate: Date = date,

        @ColumnInfo(name = "PayedCount")
        var payedCount: Int = 0,

        @ColumnInfo(name = "WorkingDaysOnly")
        var isBusinessDaysOnly: Boolean = false,

        @ColumnInfo(name = "ExecuteAutomatically", defaultValue = "0")
        var isExecuteAutomatically: Boolean = false,

        @ColumnInfo(name = "GenerateNumber", defaultValue = "0")
        var isGenerateNumber: Boolean = false
) : SyncModel()