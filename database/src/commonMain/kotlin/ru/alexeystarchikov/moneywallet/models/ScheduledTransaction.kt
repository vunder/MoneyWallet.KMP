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
    tableName = "ScheduledTransaction",
    indices = [
        Index(name = "ScheduledTransactionReceiverIndex", value = ["ReceiverReceiverID"]),
        Index(name = "ScheduledTransactionAccountIndex", value = ["AccountAccountID"]),
        Index(name = "ScheduledTransactionCategoryIndex", value = ["CategoryCategoryID"]),
        Index(name = "ScheduledTransactionProjectIndex", value = ["ProjectProjectID"]),
        Index(
            name = "ScheduledTransactionOtherTransactionIndex",
            value = ["OtherTransactionScheduleID"]
        ),
        Index(name = "ScheduledTransactionIdIndex", value = ["ScheduleID"])
    ]
)
@ColumnTypeConverters(
    DateTypeConverter::class,
    ScheduleTypeTypeConverter::class,
    BigDecimalTypeConverter::class
)
data class ScheduledTransaction(
    @PrimaryKey
    @ColumnInfo(name = "ScheduleID")
    var id: Uuid = emptyGuid(),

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

    @ColumnInfo(name = "OtherTransactionScheduleID")
    var otherTransactionId: Uuid? = null,

    @ColumnInfo(name = "Type")
    var type: ScheduleType = ScheduleType.None,

    @ColumnInfo(name = "RepeatPeriod")
    var repeatPeriod: Int? = null,

    @ColumnInfo(name = "RepeatCount")
    var repeatCount: Int? = null,

    @ColumnInfo(name = "NextPayDate")
    var nextPayDate: LocalDateTime = date,

    @ColumnInfo(name = "PayedCount")
    var payedCount: Int = 0,

    @ColumnInfo(name = "WorkingDaysOnly")
    var isBusinessDaysOnly: Boolean = false,

    @ColumnInfo(name = "ExecuteAutomatically", defaultValue = "0")
    var isExecuteAutomatically: Boolean = false,

    @ColumnInfo(name = "GenerateNumber", defaultValue = "0")
    var isGenerateNumber: Boolean = false
) : SyncModel()
