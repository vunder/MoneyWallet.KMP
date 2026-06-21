package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "Work",
//    indices = [
//        Index(name = "AccountCurrencyIndex", value = ["CurrencyCurrencyID"]),
//        Index(name = "AccountIdIndex", value = ["AccountID"])
//    ]
)
data class Work(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    val id: Uuid = emptyGuid(),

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
