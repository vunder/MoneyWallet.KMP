package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room.*
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import java.util.*

@Entity(
    tableName = "Work",
//    indices = [
//        Index(name = "AccountCurrencyIndex", value = ["CurrencyCurrencyID"]),
//        Index(name = "AccountIdIndex", value = ["AccountID"])
//    ]
)
@TypeConverters(
    UUIDTypeConverter::class,
    DateTypeConverter::class,
    LaunchTypeTypeConverter::class,
    StatusTypeConverter::class
)
data class Work(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    val name: String? = null,

    @ColumnInfo(name = "StartDate")
    val startDate: LocalDateTime = currentLocalDateTime(),

    @ColumnInfo(name = "FinishDate")
    var finishDate: LocalDateTime? = null,

    @ColumnInfo(name = "LaunchType")
    val type: LaunchType = LaunchType.Unknown,

    @ColumnInfo(name = "Status")
    var status: Status = Status.Unknown
)
