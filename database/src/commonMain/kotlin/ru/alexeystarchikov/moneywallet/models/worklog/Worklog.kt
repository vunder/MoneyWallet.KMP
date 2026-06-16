package ru.alexeystarchikov.moneywallet.models.worklog

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import kotlin.uuid.Uuid

@Entity(
    tableName = "Worklog",
//    indices = [
//        Index(name = "AccountCurrencyIndex", value = ["CurrencyCurrencyID"]),
//        Index(name = "AccountIdIndex", value = ["AccountID"])
//    ]
)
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
