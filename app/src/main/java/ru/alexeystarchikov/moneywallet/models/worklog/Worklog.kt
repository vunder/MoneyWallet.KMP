package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import java.util.*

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
    var id: UUID = emptyGuid(),

    @ColumnInfo(name = "parentId")
    var parentId: UUID = emptyGuid(),

    @ColumnInfo(name = "Name")
    var name: String? = null,

    @ColumnInfo(name = "Value")
    var value: String? = null,

    @ColumnInfo(name = "Type")
    var type: String? = null
)
