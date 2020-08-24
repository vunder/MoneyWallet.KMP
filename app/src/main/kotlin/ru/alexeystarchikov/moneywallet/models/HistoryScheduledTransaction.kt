package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.math.BigDecimal
import java.util.*

@Entity(tableName = "HistoryScheduledTransaction")
@TypeConverters(DateTypeConverter::class, ScheduleEditHistoryTypeConverter::class, ScheduleTypeTypeConverter::class, BigDecimalTypeConverter::class)
data class HistoryScheduledTransaction(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "HistoryScheduleID")
        var id: Int = 0,

        @ColumnInfo(name = "EditMode")
        var editMode: ScheduleEditHistory = ScheduleEditHistory.Create,

        @ColumnInfo(name = "ProcessingDate")
        var processingDate: Date? = null,

        @ColumnInfo(name = "ParentScheduledTransactionID")
        var parentId: Int = 0,

        @ColumnInfo(name = "ReceiverReceiverID")
        var receiverId: Int? = null,

        @ColumnInfo(name = "Date")
        var date: Date = Date(),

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

        @ColumnInfo(name = "OtherTransactionHistoryScheduleID")
        var otherId: Int? = null,

        @ColumnInfo(name = "Type")
        var type: ScheduleType = ScheduleType.None,

        @ColumnInfo(name = "RepeatPeriod")
        var repeatPeriod: Int? = null,

        @ColumnInfo(name = "RepeatCount")
        var repeatCount: Int? = null,

        @ColumnInfo(name = "NextPayDate")
        var nextPayDate: Date = Date(),

        @ColumnInfo(name = "PayedCount")
        var payedCount: Int = 0,

        @ColumnInfo(name = "WorkingDaysOnly")
        var isWorkingDaysOnly: Boolean = false,

        @ColumnInfo(name = "ExecuteAutomatically")
        var isExecuteAutomatically: Boolean = false,

        @ColumnInfo(name = "GenerateNumber", defaultValue = "0")
        var isGenerateNumber: Boolean = false
) : SyncModel()