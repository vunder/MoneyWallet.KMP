package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room.*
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
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String? = null,

    @ColumnInfo(name = "StartDate")
    var startDate: Date = Calendar.getInstance(Locale.getDefault()).time,

    @ColumnInfo(name = "FinishDate")
    var finishDate: Date? = null,

    @ColumnInfo(name = "LaunchType")
    var type: LaunchType = LaunchType.Unknown,

    @ColumnInfo(name = "Status")
    var status: Status = Status.Unknown
)
