package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Entity(
    tableName = "Worklog",
//    indices = [
//        Index(name = "AccountCurrencyIndex", value = ["CurrencyCurrencyID"]),
//        Index(name = "AccountIdIndex", value = ["AccountID"])
//    ]
)
@TypeConverters(UUIDTypeConverter::class)
data class Worklog(
    @PrimaryKey
    @ColumnInfo(name = "Id")
    var id: Uuid = emptyGuid(),

    @ColumnInfo(name = "parentId")
    var parentId: Uuid = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String? = null,

    @ColumnInfo(name = "Value")
    var value: String? = null,

    @ColumnInfo(name = "Type")
    var type: String? = null
)
